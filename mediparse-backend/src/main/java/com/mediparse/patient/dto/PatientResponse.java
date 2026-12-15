package com.mediparse.patient.dto;

import com.mediparse.patient.entity.Patient;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PatientResponse(
        UUID id,
        String fullName,
        LocalDate dateOfBirth,
        Integer age,
        String gender,
        String phoneNumber,
        String address,
        String patientIdentifier,
        Instant createdAt,
        Instant updatedAt
) {
    public static PatientResponse from(Patient patient) {
        return new PatientResponse(
                patient.getId(),
                patient.getFullName(),
                patient.getDateOfBirth(),
                patient.getAge(),
                patient.getGender(),
                patient.getPhoneNumber(),
                patient.getAddress(),
                patient.getPatientIdentifier(),
                patient.getCreatedAt(),
                patient.getUpdatedAt()
        );
    }
}
