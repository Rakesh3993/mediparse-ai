package com.mediparse.extraction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FastApiJobStatusResponse(
        String jobId,
        String status,
        String errorCode,
        String errorMessage,
        ExtractionResponseDto result
) {
}
