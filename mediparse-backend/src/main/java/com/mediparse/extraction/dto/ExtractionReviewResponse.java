package com.mediparse.extraction.dto;

import com.mediparse.document.entity.ProcessingStatus;
import com.mediparse.patient.dto.PatientMatchResult;

import java.time.Instant;
import java.util.UUID;

public record ExtractionReviewResponse(
        UUID documentId,
        ProcessingStatus processingStatus,
        ExtractionJobResponse job,
        boolean confirmed,
        Instant confirmedAt,
        PatientMatchResult patientMatch,
        ExtractionResponseDto extractedData
) {
}
