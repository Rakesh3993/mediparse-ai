package com.mediparse.patient.service;

import com.mediparse.common.exception.BadRequestException;
import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.patient.dto.PatientRequest;
import com.mediparse.patient.dto.PatientResponse;
import com.mediparse.patient.entity.Patient;
import com.mediparse.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;

    @Transactional
    public PatientResponse createPatient(UUID ownerUserId, PatientRequest request) {
        Patient patient = Patient.builder()
                .ownerUserId(ownerUserId)
                .fullName(request.fullName().trim())
                .dateOfBirth(request.dateOfBirth())
                .age(request.dateOfBirth() == null ? request.age() : null)
                .gender(trimOrNull(request.gender()))
                .phoneNumber(trimOrNull(request.phoneNumber()))
                .address(trimOrNull(request.address()))
                .patientIdentifier(trimOrNull(request.patientIdentifier()))
                .build();
        return PatientResponse.from(patientRepository.save(patient));
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> listPatients(UUID ownerUserId) {
        return patientRepository.findAllByOwnerUserIdOrderByFullNameAsc(ownerUserId)
                .stream()
                .map(PatientResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatient(UUID ownerUserId, UUID patientId) {
        return PatientResponse.from(getOwnedPatientEntity(ownerUserId, patientId));
    }

    @Transactional(readOnly = true)
    public Patient getOwnedPatientEntity(UUID ownerUserId, UUID patientId) {
        return patientRepository.findByIdAndOwnerUserId(patientId, ownerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", patientId));
    }

    @Transactional
    public PatientResponse updatePatient(UUID ownerUserId, UUID patientId, PatientRequest request) {
        Patient patient = getOwnedPatientEntity(ownerUserId, patientId);
        patient.setFullName(request.fullName().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setAge(request.dateOfBirth() == null ? request.age() : null);
        patient.setGender(trimOrNull(request.gender()));
        patient.setPhoneNumber(trimOrNull(request.phoneNumber()));
        patient.setAddress(trimOrNull(request.address()));
        patient.setPatientIdentifier(trimOrNull(request.patientIdentifier()));
        return PatientResponse.from(patientRepository.save(patient));
    }

    @Transactional
    public void validateOwnership(UUID ownerUserId, UUID patientId) {
        if (!patientRepository.existsByIdAndOwnerUserId(patientId, ownerUserId)) {
            throw new BadRequestException("PATIENT_NOT_OWNED", "Selected patient does not belong to the authenticated user");
        }
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
