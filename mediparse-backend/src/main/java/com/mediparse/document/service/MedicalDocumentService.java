package com.mediparse.document.service;

import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.document.dto.DocumentResponse;
import com.mediparse.document.dto.DocumentUploadResponse;
import com.mediparse.document.entity.DocumentType;
import com.mediparse.document.entity.MedicalDocument;
import com.mediparse.document.entity.ProcessingStatus;
import com.mediparse.document.repository.MedicalDocumentRepository;
import com.mediparse.extraction.entity.ExtractionJob;
import com.mediparse.extraction.entity.ExtractionJobStatus;
import com.mediparse.extraction.repository.ExtractionJobRepository;
import com.mediparse.extraction.service.ExtractionOrchestratorService;
import com.mediparse.patient.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MedicalDocumentService {

    private final MedicalDocumentRepository documentRepository;
    private final ExtractionJobRepository extractionJobRepository;
    private final DocumentStorageService storageService;
    private final PatientService patientService;
    private final ExtractionOrchestratorService extractionOrchestratorService;

    @Transactional
    public DocumentUploadResponse uploadDocument(
            UUID ownerUserId,
            MultipartFile file,
            DocumentType documentType,
            UUID patientId
    ) {
        if (patientId != null) {
            patientService.validateOwnership(ownerUserId, patientId);
        }

        DocumentStorageService.StoredFile stored = storageService.store(ownerUserId, file);

        MedicalDocument document = MedicalDocument.builder()
                .ownerUserId(ownerUserId)
                .patientId(patientId)
                .originalFileName(stored.originalFileName())
                .storedFileName(stored.storedFileName())
                .fileType(stored.contentType())
                .fileSize(stored.size())
                .storagePath(stored.storagePath())
                .documentType(documentType != null ? documentType : DocumentType.PRESCRIPTION)
                .processingStatus(ProcessingStatus.QUEUED)
                .build();
        document = documentRepository.save(document);

        ExtractionJob job = ExtractionJob.builder()
                .documentId(document.getId())
                .ownerUserId(ownerUserId)
                .idempotencyKey("doc-" + document.getId() + "-" + UUID.randomUUID())
                .status(ExtractionJobStatus.QUEUED)
                .build();
        job = extractionJobRepository.save(job);

        final UUID jobId = job.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    extractionOrchestratorService.submitExtractionAsync(jobId);
                }
            });
        } else {
            extractionOrchestratorService.submitExtractionAsync(jobId);
        }

        return new DocumentUploadResponse(
                document.getId(),
                job.getId(),
                document.getDocumentType(),
                document.getProcessingStatus(),
                job.getStatus(),
                document.getUploadedAt()
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<DocumentResponse> listDocuments(
            UUID ownerUserId,
            UUID patientId,
            DocumentType documentType,
            Pageable pageable
    ) {
        Page<MedicalDocument> page;
        if (patientId != null) {
            patientService.validateOwnership(ownerUserId, patientId);
            page = documentRepository.findAllByOwnerUserIdAndPatientIdOrderByUploadedAtDesc(
                    ownerUserId, patientId, pageable);
        } else if (documentType != null) {
            page = documentRepository.findAllByOwnerUserIdAndDocumentTypeOrderByUploadedAtDesc(
                    ownerUserId, documentType, pageable);
        } else {
            page = documentRepository.findAllByOwnerUserIdOrderByUploadedAtDesc(ownerUserId, pageable);
        }
        return PagedResponse.from(page.map(DocumentResponse::from));
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(UUID ownerUserId, UUID documentId) {
        MedicalDocument doc = getOwnedDocument(ownerUserId, documentId);
        return DocumentResponse.from(doc);
    }

    @Transactional(readOnly = true)
    public DocumentFileResource loadDocumentFile(UUID ownerUserId, UUID documentId) {
        MedicalDocument doc = getOwnedDocument(ownerUserId, documentId);
        Resource resource = storageService.loadAsResource(doc.getStoragePath());
        return new DocumentFileResource(doc.getOriginalFileName(), doc.getFileType(), resource);
    }

    @Transactional(readOnly = true)
    public MedicalDocument getOwnedDocument(UUID ownerUserId, UUID documentId) {
        return documentRepository.findByIdAndOwnerUserId(documentId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("MedicalDocument", documentId));
    }

    public record DocumentFileResource(String fileName, String contentType, Resource resource) {
    }
}
