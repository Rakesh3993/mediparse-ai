package com.mediparse.extraction.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.common.exception.UnauthorizedException;
import com.mediparse.document.entity.MedicalDocument;
import com.mediparse.document.entity.ProcessingStatus;
import com.mediparse.document.repository.MedicalDocumentRepository;
import com.mediparse.extraction.client.FastApiExtractionClient;
import com.mediparse.extraction.dto.*;
import com.mediparse.extraction.entity.ExtractionDraft;
import com.mediparse.extraction.entity.ExtractionJob;
import com.mediparse.extraction.entity.ExtractionJobStatus;
import com.mediparse.extraction.entity.PatientMatchStatus;
import com.mediparse.extraction.repository.ExtractionDraftRepository;
import com.mediparse.extraction.repository.ExtractionJobRepository;
import com.mediparse.patient.dto.PatientMatchResult;
import com.mediparse.patient.service.PatientMatchingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
public class ExtractionOrchestratorService {

    private final ExtractionJobRepository extractionJobRepository;
    private final ExtractionDraftRepository extractionDraftRepository;
    private final MedicalDocumentRepository medicalDocumentRepository;
    private final FastApiExtractionClient fastApiClient;
    private final PatientMatchingService patientMatchingService;
    private final ObjectMapper objectMapper;
    private final String internalToken;

    public ExtractionOrchestratorService(
            ExtractionJobRepository extractionJobRepository,
            ExtractionDraftRepository extractionDraftRepository,
            MedicalDocumentRepository medicalDocumentRepository,
            FastApiExtractionClient fastApiClient,
            PatientMatchingService patientMatchingService,
            ObjectMapper objectMapper,
            @Value("${mediparse.ai-service.internal-token}") String internalToken
    ) {
        this.extractionJobRepository = extractionJobRepository;
        this.extractionDraftRepository = extractionDraftRepository;
        this.medicalDocumentRepository = medicalDocumentRepository;
        this.fastApiClient = fastApiClient;
        this.patientMatchingService = patientMatchingService;
        this.objectMapper = objectMapper;
        this.internalToken = internalToken;
    }

    @Async("extractionExecutor")
    @Transactional
    public void submitExtractionAsync(UUID jobId) {
        ExtractionJob job = extractionJobRepository.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }
        MedicalDocument document = medicalDocumentRepository.findById(job.getDocumentId()).orElse(null);
        if (document == null) {
            return;
        }

        job.setStatus(ExtractionJobStatus.PROCESSING);
        job.setStartedAt(Instant.now());
        extractionJobRepository.save(job);

        document.setProcessingStatus(ProcessingStatus.PROCESSING);
        medicalDocumentRepository.save(document);

        try {
            FastApiSubmitRequest request = new FastApiSubmitRequest(
                    job.getId(),
                    document.getId(),
                    job.getIdempotencyKey(),
                    document.getDocumentType().name(),
                    document.getFileType(),
                    document.getStoragePath(),
                    document.getOriginalFileName()
            );

            FastApiJobStatusResponse response = fastApiClient.submitExtraction(request);
            if (response != null) {
                if (response.jobId() != null && !response.jobId().isBlank()) {
                    job.setExternalJobId(response.jobId());
                }
                applyFastApiResponse(job, document, response);
            }
        } catch (Exception ex) {
            log.error("Extraction submission failed for job {}: {}", job.getId(), ex.getMessage());
            job.setRetryCount(job.getRetryCount() + 1);
            job.setStatus(ExtractionJobStatus.FAILED);
            job.setErrorCode("SUBMISSION_FAILED");
            job.setErrorMessage(ex.getMessage());
            job.setCompletedAt(Instant.now());
            extractionJobRepository.save(job);

            document.setProcessingStatus(ProcessingStatus.FAILED);
            medicalDocumentRepository.save(document);
        }
    }

    @Transactional
    public ExtractionJobResponse getJobStatus(UUID ownerUserId, UUID jobId) {
        ExtractionJob job = extractionJobRepository.findByIdAndOwnerUserId(jobId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("ExtractionJob", jobId));

        if (job.getStatus() == ExtractionJobStatus.PROCESSING && job.getExternalJobId() != null) {
            refreshFromFastApi(job);
        }
        return ExtractionJobResponse.from(job);
    }

    @Transactional
    public ExtractionReviewResponse getDocumentExtraction(UUID ownerUserId, UUID documentId) {
        MedicalDocument document = medicalDocumentRepository.findByIdAndOwnerUserId(documentId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("MedicalDocument", documentId));

        ExtractionJob job = extractionJobRepository
                .findTopByDocumentIdAndOwnerUserIdOrderByCreatedAtDesc(documentId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("ExtractionJob for document", documentId));

        if (job.getStatus() == ExtractionJobStatus.PROCESSING && job.getExternalJobId() != null) {
            refreshFromFastApi(job);
            document = medicalDocumentRepository.findById(documentId).orElse(document);
        }

        ExtractionDraft draft = extractionDraftRepository.findByDocumentIdAndOwnerUserId(documentId, ownerUserId)
                .orElse(null);

        ExtractionResponseDto extractedData = null;
        PatientMatchResult matchResult = null;
        boolean confirmed = false;
        Instant confirmedAt = null;

        if (draft != null) {
            extractedData = deserializePayload(draft.getRawPayloadJson());
            confirmed = draft.isConfirmed();
            confirmedAt = draft.getConfirmedAt();
            String extractedName = extractedData != null && extractedData.patient() != null
                    ? extractedData.patient().name()
                    : draft.getExtractedPatientName();
            Double nameConfidence = extractedData != null && extractedData.patient() != null
                    ? extractedData.patient().confidence()
                    : null;
            matchResult = patientMatchingService.matchPatient(ownerUserId, extractedName, nameConfidence);
        }

        return new ExtractionReviewResponse(
                document.getId(),
                document.getProcessingStatus(),
                ExtractionJobResponse.from(job),
                confirmed,
                confirmedAt,
                matchResult,
                extractedData
        );
    }

    @Transactional
    public void handleCallback(String providedToken, FastApiJobStatusResponse callback) {
        if (providedToken == null || !MessageDigest.isEqual(
                providedToken.getBytes(StandardCharsets.UTF_8),
                internalToken.getBytes(StandardCharsets.UTF_8))) {
            throw new UnauthorizedException("Invalid internal token");
        }
        if (callback == null || callback.jobId() == null) {
            return;
        }

        ExtractionJob job = extractionJobRepository.findByExternalJobId(callback.jobId())
                .orElseGet(() -> tryFindByUuid(callback.jobId()));
        if (job == null) {
            throw new ResourceNotFoundException("ExtractionJob", callback.jobId());
        }

        MedicalDocument document = medicalDocumentRepository.findById(job.getDocumentId())
                .orElseThrow(() -> new ResourceNotFoundException("MedicalDocument", job.getDocumentId()));

        applyFastApiResponse(job, document, callback);
    }

    private void refreshFromFastApi(ExtractionJob job) {
        try {
            FastApiJobStatusResponse response = fastApiClient.getExtractionStatus(job.getExternalJobId());
            if (response != null) {
                MedicalDocument document = medicalDocumentRepository.findById(job.getDocumentId()).orElse(null);
                if (document != null) {
                    applyFastApiResponse(job, document, response);
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to refresh extraction job {} from FastAPI: {}", job.getId(), ex.getMessage());
        }
    }

    private void applyFastApiResponse(ExtractionJob job, MedicalDocument document, FastApiJobStatusResponse response) {
        ExtractionJobStatus mappedStatus = mapStatus(response.status());
        job.setStatus(mappedStatus);
        job.setErrorCode(response.errorCode());
        job.setErrorMessage(response.errorMessage());

        if (mappedStatus == ExtractionJobStatus.COMPLETED || mappedStatus == ExtractionJobStatus.PARTIALLY_COMPLETED) {
            job.setCompletedAt(Instant.now());
            extractionJobRepository.save(job);

            ExtractionResponseDto sanitized = sanitizeExtractionResult(response.result());
            saveOrUpdateDraft(job, document, sanitized);

            document.setProcessingStatus(mappedStatus == ExtractionJobStatus.PARTIALLY_COMPLETED
                    ? ProcessingStatus.PARTIALLY_COMPLETED
                    : ProcessingStatus.EXTRACTED);
            medicalDocumentRepository.save(document);
        } else if (mappedStatus == ExtractionJobStatus.FAILED) {
            job.setCompletedAt(Instant.now());
            extractionJobRepository.save(job);
            document.setProcessingStatus(ProcessingStatus.FAILED);
            medicalDocumentRepository.save(document);
        } else {
            extractionJobRepository.save(job);
        }
    }

    private void saveOrUpdateDraft(ExtractionJob job, MedicalDocument document, ExtractionResponseDto sanitized) {
        String extractedName = sanitized.patient() != null ? sanitized.patient().name() : null;
        Double confidence = sanitized.patient() != null ? sanitized.patient().confidence() : null;
        PatientMatchResult matchResult = patientMatchingService.matchPatient(
                document.getOwnerUserId(),
                extractedName,
                confidence
        );

        ExtractionDraft draft = extractionDraftRepository
                .findByDocumentIdAndOwnerUserId(document.getId(), document.getOwnerUserId())
                .orElseGet(() -> ExtractionDraft.builder()
                        .documentId(document.getId())
                        .extractionJobId(job.getId())
                        .ownerUserId(document.getOwnerUserId())
                        .build());

        draft.setExtractionJobId(job.getId());
        draft.setRawPayloadJson(serializePayload(sanitized));
        draft.setExtractedPatientName(extractedName);
        draft.setPatientMatchStatus(matchResult.status() != null ? matchResult.status() : PatientMatchStatus.MISSING_NAME);
        draft.setSuggestedPatientId(matchResult.suggestedPatientId());
        extractionDraftRepository.save(draft);
    }

    private ExtractionResponseDto sanitizeExtractionResult(ExtractionResponseDto raw) {
        if (raw == null) {
            return new ExtractionResponseDto(null, null, null, null, null, List.of(), List.of(), null, null);
        }
        List<ExtractionResponseDto.MedicineDto> validMedicines = raw.medicines().stream()
                .filter(m -> (m.normalizedName() != null && !m.normalizedName().isBlank())
                        || (m.originalName() != null && !m.originalName().isBlank()))
                .toList();

        List<ExtractionResponseDto.VitalDto> validVitals = raw.vitals().stream()
                .filter(v -> v.type() != null && !v.type().isBlank()
                        && (v.value() != null || v.systolicValue() != null || v.diastolicValue() != null))
                .toList();

        return new ExtractionResponseDto(
                raw.documentClassification(),
                raw.hospital(),
                raw.doctor(),
                raw.patient(),
                raw.prescription(),
                validMedicines,
                validVitals,
                raw.overallConfidence(),
                raw.metadata()
        );
    }

    private ExtractionJobStatus mapStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return ExtractionJobStatus.PROCESSING;
        }
        return switch (rawStatus.trim().toUpperCase(Locale.ROOT)) {
            case "QUEUED" -> ExtractionJobStatus.QUEUED;
            case "COMPLETED" -> ExtractionJobStatus.COMPLETED;
            case "PARTIALLY_COMPLETED" -> ExtractionJobStatus.PARTIALLY_COMPLETED;
            case "FAILED" -> ExtractionJobStatus.FAILED;
            default -> ExtractionJobStatus.PROCESSING;
        };
    }

    private ExtractionJob tryFindByUuid(String id) {
        try {
            return extractionJobRepository.findById(UUID.fromString(id)).orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String serializePayload(ExtractionResponseDto dto) {
        try {
            return objectMapper.writeValueAsString(dto);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize extraction payload", e);
        }
    }

    private ExtractionResponseDto deserializePayload(String json) {
        try {
            return objectMapper.readValue(json, ExtractionResponseDto.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize extraction payload", e);
        }
    }
}
