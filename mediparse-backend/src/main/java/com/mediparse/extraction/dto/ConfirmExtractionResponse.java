package com.mediparse.extraction.dto;

import java.time.Instant;
import java.util.UUID;

public record ConfirmExtractionResponse(
        UUID documentId,
        UUID patientId,
        UUID prescriptionId,
        UUID doctorId,
        UUID hospitalId,
        int medicationsCount,
        int vitalsCount,
        int diagnosesCount,
        int investigationsCount,
        String extractedPatientNamePreserved,
        Instant confirmedAt
) {
}
