package com.mediparse.prescription.service;

import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.diagnosis.dto.DiagnosisResponse;
import com.mediparse.diagnosis.repository.DiagnosisRepository;
import com.mediparse.doctor.dto.DoctorResponse;
import com.mediparse.doctor.repository.DoctorRepository;
import com.mediparse.hospital.dto.HospitalResponse;
import com.mediparse.hospital.repository.HospitalRepository;
import com.mediparse.investigation.dto.InvestigationResponse;
import com.mediparse.investigation.repository.InvestigationRepository;
import com.mediparse.medication.dto.MedicationResponse;
import com.mediparse.medication.repository.MedicationRepository;
import com.mediparse.patient.service.PatientService;
import com.mediparse.prescription.dto.PrescriptionDetailResponse;
import com.mediparse.prescription.dto.PrescriptionResponse;
import com.mediparse.prescription.entity.Prescription;
import com.mediparse.prescription.repository.PrescriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final DoctorRepository doctorRepository;
    private final HospitalRepository hospitalRepository;
    private final MedicationRepository medicationRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final InvestigationRepository investigationRepository;
    private final PatientService patientService;

    @Transactional(readOnly = true)
    public PagedResponse<PrescriptionResponse> listPrescriptions(UUID ownerUserId, UUID patientId, Pageable pageable) {
        Page<PrescriptionResponse> page;
        if (patientId != null) {
            patientService.validateOwnership(ownerUserId, patientId);
            page = prescriptionRepository
                    .findAllByOwnerUserIdAndPatientIdOrderByPrescriptionDateDescCreatedAtDesc(
                            ownerUserId, patientId, pageable)
                    .map(PrescriptionResponse::from);
        } else {
            page = prescriptionRepository
                    .findAllByOwnerUserIdOrderByPrescriptionDateDescCreatedAtDesc(ownerUserId, pageable)
                    .map(PrescriptionResponse::from);
        }
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PrescriptionDetailResponse getPrescriptionDetail(UUID ownerUserId, UUID prescriptionId) {
        Prescription prescription = prescriptionRepository.findByIdAndOwnerUserId(prescriptionId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription", prescriptionId));

        DoctorResponse doctor = prescription.getDoctorId() != null
                ? doctorRepository.findByIdAndOwnerUserId(prescription.getDoctorId(), ownerUserId)
                .map(DoctorResponse::from).orElse(null)
                : null;

        HospitalResponse hospital = prescription.getHospitalId() != null
                ? hospitalRepository.findByIdAndOwnerUserId(prescription.getHospitalId(), ownerUserId)
                .map(HospitalResponse::from).orElse(null)
                : null;

        List<MedicationResponse> medications = medicationRepository
                .findAllByPrescriptionIdAndOwnerUserId(prescriptionId, ownerUserId)
                .stream().map(MedicationResponse::from).toList();

        List<DiagnosisResponse> diagnoses = diagnosisRepository
                .findAllByPrescriptionIdAndOwnerUserId(prescriptionId, ownerUserId)
                .stream().map(DiagnosisResponse::from).toList();

        List<InvestigationResponse> investigations = investigationRepository
                .findAllByPrescriptionIdAndOwnerUserId(prescriptionId, ownerUserId)
                .stream().map(InvestigationResponse::from).toList();

        return new PrescriptionDetailResponse(
                PrescriptionResponse.from(prescription),
                doctor,
                hospital,
                medications,
                diagnoses,
                investigations
        );
    }
}
