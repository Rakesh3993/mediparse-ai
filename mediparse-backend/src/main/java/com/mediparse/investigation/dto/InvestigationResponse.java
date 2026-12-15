package com.mediparse.investigation.dto;

import com.mediparse.investigation.entity.Investigation;

import java.time.Instant;
import java.util.UUID;

public record InvestigationResponse(
        UUID id,
        UUID prescriptionId,
        UUID patientId,
        String name,
        String investigationType,
        String instructions,
        Instant createdAt
) {
    public static InvestigationResponse from(Investigation i) {
        return new InvestigationResponse(
                i.getId(),
                i.getPrescriptionId(),
                i.getPatientId(),
                i.getName(),
                i.getInvestigationType(),
                i.getInstructions(),
                i.getCreatedAt()
        );
    }
}
