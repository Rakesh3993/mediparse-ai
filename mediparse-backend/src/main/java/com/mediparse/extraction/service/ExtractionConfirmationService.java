package com.mediparse.extraction.service;

import com.mediparse.common.exception.BadRequestException;
import com.mediparse.common.exception.ConflictException;
import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.diagnosis.entity.Diagnosis;
import com.mediparse.diagnosis.repository.DiagnosisRepository;
import com.mediparse.doctor.entity.Doctor;
import com.mediparse.doctor.repository.DoctorRepository;
import com.mediparse.document.entity.MedicalDocument;
import com.mediparse.document.entity.ProcessingStatus;
import com.mediparse.document.repository.MedicalDocumentRepository;
import com.mediparse.extraction.dto.ConfirmExtractionRequest;
import com.mediparse.extraction.dto.ConfirmExtractionResponse;
import com.mediparse.extraction.entity.ExtractionDraft;
import com.mediparse.extraction.entity.PatientMatchStatus;
import com.mediparse.extraction.repository.ExtractionDraftRepository;
import com.mediparse.hospital.entity.Hospital;
import com.mediparse.hospital.repository.HospitalRepository;
import com.mediparse.investigation.entity.Investigation;
import com.mediparse.investigation.repository.InvestigationRepository;
import com.mediparse.medication.entity.Medication;
import com.mediparse.medication.repository.MedicationRepository;
import com.mediparse.patient.dto.PatientResponse;
import com.mediparse.patient.entity.Patient;
import com.mediparse.patient.repository.PatientRepository;
import com.mediparse.patient.service.PatientMatchingService;
import com.mediparse.patient.service.PatientService;
import com.mediparse.prescription.entity.ConfirmationStatus;
import com.mediparse.prescription.entity.Prescription;
import com.mediparse.prescription.repository.PrescriptionRepository;
import com.mediparse.vital.entity.Vital;
import com.mediparse.vital.entity.VitalSource;
import com.mediparse.vital.repository.VitalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExtractionConfirmationService {

    private final MedicalDocumentRepository documentRepository;
    private final ExtractionDraftRepository draftRepository;
    private final PatientService patientService;
    private final PatientRepository patientRepository;
    private final PatientMatchingService patientMatchingService;
    private final DoctorRepository doctorRepository;
    private final HospitalRepository hospitalRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicationRepository medicationRepository;
    private final VitalRepository vitalRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final InvestigationRepository investigationRepository;

    @Transactional
    public ConfirmExtractionResponse confirmExtraction(
            UUID ownerUserId,
            UUID documentId,
            ConfirmExtractionRequest request
    ) {
        MedicalDocument document = documentRepository.findByIdAndOwnerUserId(documentId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("MedicalDocument", documentId));

        ExtractionDraft draft = draftRepository.findByDocumentIdAndOwnerUserId(documentId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("ExtractionDraft for document", documentId));

        if (draft.isConfirmed()) {
            throw new ConflictException("ALREADY_CONFIRMED", "Document extraction has already been confirmed");
        }

        Patient patient = resolveAndValidatePatient(ownerUserId, draft, request);

        Doctor doctor = resolveDoctor(ownerUserId, request.doctor());
        Hospital hospital = resolveHospital(ownerUserId, request.hospital());

        UUID prescriptionId = null;
        if (shouldCreatePrescription(request, doctor, hospital)) {
            ConfirmExtractionRequest.PrescriptionConfirmDto rxDto = request.prescription();
            Prescription prescription = Prescription.builder()
                    .ownerUserId(ownerUserId)
                    .documentId(document.getId())
                    .patientId(patient.getId())
                    .doctorId(doctor != null ? doctor.getId() : null)
                    .hospitalId(hospital != null ? hospital.getId() : null)
                    .prescriptionDate(rxDto != null ? rxDto.prescriptionDate() : null)
                    .diagnosisSummary(rxDto != null ? rxDto.diagnosisSummary() : null)
                    .chiefComplaints(rxDto != null ? rxDto.chiefComplaints() : null)
                    .clinicalNotes(rxDto != null ? rxDto.clinicalNotes() : null)
                    .advice(rxDto != null ? rxDto.advice() : null)
                    .followUpDate(rxDto != null ? rxDto.followUpDate() : null)
                    .confirmationStatus(request.confirmationStatus() != null
                            ? request.confirmationStatus()
                            : ConfirmationStatus.CONFIRMED)
                    .build();
            prescription = prescriptionRepository.save(prescription);
            prescriptionId = prescription.getId();

            for (ConfirmExtractionRequest.MedicineConfirmDto med : request.medicines()) {
                Medication entity = Medication.builder()
                        .ownerUserId(ownerUserId)
                        .prescriptionId(prescription.getId())
                        .patientId(patient.getId())
                        .originalExtractedName(med.originalExtractedName())
                        .normalizedName(med.normalizedName().trim())
                        .brandName(med.brandName())
                        .genericName(med.genericName())
                        .strength(med.strength())
                        .dosageForm(med.dosageForm())
                        .route(med.route())
                        .dosage(med.dosage())
                        .frequency(med.frequency())
                        .duration(med.duration())
                        .quantity(med.quantity())
                        .timing(med.timing())
                        .foodInstruction(med.foodInstruction())
                        .specialInstructions(med.specialInstructions())
                        .startDate(med.startDate())
                        .endDate(med.endDate())
                        .build();
                medicationRepository.save(entity);
            }

            for (ConfirmExtractionRequest.DiagnosisConfirmDto diag : request.diagnoses()) {
                Diagnosis entity = Diagnosis.builder()
                        .ownerUserId(ownerUserId)
                        .prescriptionId(prescription.getId())
                        .patientId(patient.getId())
                        .name(diag.name().trim())
                        .description(diag.description())
                        .build();
                diagnosisRepository.save(entity);
            }

            for (ConfirmExtractionRequest.InvestigationConfirmDto inv : request.investigations()) {
                Investigation entity = Investigation.builder()
                        .ownerUserId(ownerUserId)
                        .prescriptionId(prescription.getId())
                        .patientId(patient.getId())
                        .name(inv.name().trim())
                        .investigationType(inv.investigationType())
                        .instructions(inv.instructions())
                        .build();
                investigationRepository.save(entity);
            }
        }

        for (ConfirmExtractionRequest.VitalConfirmDto vitalDto : request.vitals()) {
            Vital vital = Vital.builder()
                    .ownerUserId(ownerUserId)
                    .documentId(document.getId())
                    .patientId(patient.getId())
                    .vitalType(vitalDto.vitalType())
                    .value(vitalDto.value())
                    .unit(vitalDto.unit())
                    .systolicValue(vitalDto.systolicValue())
                    .diastolicValue(vitalDto.diastolicValue())
                    .measurementDate(vitalDto.measurementDate() != null ? vitalDto.measurementDate() : Instant.now())
                    .source(VitalSource.EXTRACTED_CONFIRMED)
                    .build();
            vitalRepository.save(vital);
        }

        Instant confirmedAt = Instant.now();
        document.setPatientId(patient.getId());
        document.setProcessingStatus(ProcessingStatus.CONFIRMED);
        documentRepository.save(document);

        draft.setConfirmed(true);
        draft.setConfirmedAt(confirmedAt);
        draft.setPatientMatchStatus(PatientMatchStatus.CONFIRMED);
        draftRepository.save(draft);

        return new ConfirmExtractionResponse(
                document.getId(),
                patient.getId(),
                prescriptionId,
                doctor != null ? doctor.getId() : null,
                hospital != null ? hospital.getId() : null,
                request.medicines().size(),
                request.vitals().size(),
                request.diagnoses().size(),
                request.investigations().size(),
                draft.getExtractedPatientName(),
                confirmedAt
        );
    }

    private Patient resolveAndValidatePatient(
            UUID ownerUserId,
            ExtractionDraft draft,
            ConfirmExtractionRequest request
    ) {
        if (request.selectedPatientId() == null && request.newPatient() == null) {
            throw new BadRequestException(
                    "PATIENT_REQUIRED",
                    "Either selectedPatientId or newPatient must be provided"
            );
        }

        Patient patient;
        if (request.newPatient() != null) {
            PatientResponse created = patientService.createPatient(ownerUserId, request.newPatient());
            patient = patientService.getOwnedPatientEntity(ownerUserId, created.id());
        } else {
            patient = patientService.getOwnedPatientEntity(ownerUserId, request.selectedPatientId());
            if (request.updatePatientInfo() != null) {
                patientService.updatePatient(ownerUserId, patient.getId(), request.updatePatientInfo());
                patient = patientRepository.findById(patient.getId()).orElse(patient);
            }
        }

        String extractedName = draft.getExtractedPatientName();
        if (extractedName != null && !extractedName.isBlank()
                && !patientMatchingService.namesMatch(extractedName, patient.getFullName())
                && !request.confirmProfileSwitch()) {
            throw new BadRequestException(
                    "PATIENT_MISMATCH_CONFIRMATION_REQUIRED",
                    "Extracted patient name '" + extractedName + "' does not match selected patient '"
                            + patient.getFullName() + "'. Set confirmProfileSwitch=true to confirm saving to this profile."
            );
        }

        return patient;
    }

    private Doctor resolveDoctor(UUID ownerUserId, ConfirmExtractionRequest.DoctorConfirmDto dto) {
        if (dto == null || dto.name() == null || dto.name().isBlank()) {
            return null;
        }
        String trimmedName = dto.name().trim();
        return doctorRepository.findFirstByOwnerUserIdAndNameIgnoreCase(ownerUserId, trimmedName)
                .map(existing -> {
                    if (dto.qualifications() != null) existing.setQualifications(dto.qualifications());
                    if (dto.specialization() != null) existing.setSpecialization(dto.specialization());
                    if (dto.registrationNumber() != null) existing.setRegistrationNumber(dto.registrationNumber());
                    if (dto.phoneNumber() != null) existing.setPhoneNumber(dto.phoneNumber());
                    if (dto.email() != null) existing.setEmail(dto.email());
                    return doctorRepository.save(existing);
                })
                .orElseGet(() -> doctorRepository.save(Doctor.builder()
                        .ownerUserId(ownerUserId)
                        .name(trimmedName)
                        .qualifications(dto.qualifications())
                        .specialization(dto.specialization())
                        .registrationNumber(dto.registrationNumber())
                        .phoneNumber(dto.phoneNumber())
                        .email(dto.email())
                        .build()));
    }

    private Hospital resolveHospital(UUID ownerUserId, ConfirmExtractionRequest.HospitalConfirmDto dto) {
        if (dto == null || dto.name() == null || dto.name().isBlank()) {
            return null;
        }
        String trimmedName = dto.name().trim();
        return hospitalRepository.findFirstByOwnerUserIdAndNameIgnoreCase(ownerUserId, trimmedName)
                .map(existing -> {
                    if (dto.address() != null) existing.setAddress(dto.address());
                    if (dto.city() != null) existing.setCity(dto.city());
                    if (dto.state() != null) existing.setState(dto.state());
                    if (dto.country() != null) existing.setCountry(dto.country());
                    if (dto.pinCode() != null) existing.setPinCode(dto.pinCode());
                    if (dto.phoneNumber() != null) existing.setPhoneNumber(dto.phoneNumber());
                    if (dto.email() != null) existing.setEmail(dto.email());
                    if (dto.website() != null) existing.setWebsite(dto.website());
                    return hospitalRepository.save(existing);
                })
                .orElseGet(() -> hospitalRepository.save(Hospital.builder()
                        .ownerUserId(ownerUserId)
                        .name(trimmedName)
                        .address(dto.address())
                        .city(dto.city())
                        .state(dto.state())
                        .country(dto.country())
                        .pinCode(dto.pinCode())
                        .phoneNumber(dto.phoneNumber())
                        .email(dto.email())
                        .website(dto.website())
                        .build()));
    }

    private boolean shouldCreatePrescription(ConfirmExtractionRequest request, Doctor doctor, Hospital hospital) {
        return request.prescription() != null
                || !request.medicines().isEmpty()
                || !request.diagnoses().isEmpty()
                || !request.investigations().isEmpty()
                || doctor != null
                || hospital != null;
    }
}
