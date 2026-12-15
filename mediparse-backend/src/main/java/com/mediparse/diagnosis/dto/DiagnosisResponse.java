package com.mediparse.diagnosis.dto;

import com.mediparse.diagnosis.entity.Diagnosis;

import java.time.Instant;
import java.util.UUID;

public record DiagnosisResponse(
        UUID id,
        UUID prescriptionId,
        UUID patientId,
        String name,
        String description,
        Instant createdAt
) {
    public static DiagnosisResponse from(Diagnosis d) {
        return new DiagnosisResponse(
                d.getId(),
                d.getPrescriptionId(),
                d.getPatientId(),
                d.getName(),
                d.getDescription(),
                d.getCreatedAt()
        );
    }
}
