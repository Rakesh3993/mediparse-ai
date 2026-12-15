package com.mediparse.patient.dto;

import com.mediparse.extraction.entity.PatientMatchStatus;

import java.util.List;
import java.util.UUID;

public record PatientMatchResult(
        PatientMatchStatus status,
        String extractedPatientName,
        UUID suggestedPatientId,
        List<PatientResponse> candidates,
        String message
) {
}
