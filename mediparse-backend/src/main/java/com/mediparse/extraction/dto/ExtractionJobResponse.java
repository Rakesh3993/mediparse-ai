package com.mediparse.extraction.dto;

import com.mediparse.extraction.entity.ExtractionJob;
import com.mediparse.extraction.entity.ExtractionJobStatus;

import java.time.Instant;
import java.util.UUID;

public record ExtractionJobResponse(
        UUID id,
        UUID documentId,
        String externalJobId,
        ExtractionJobStatus status,
        int retryCount,
        String errorCode,
        String errorMessage,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static ExtractionJobResponse from(ExtractionJob job) {
        return new ExtractionJobResponse(
                job.getId(),
                job.getDocumentId(),
                job.getExternalJobId(),
                job.getStatus(),
                job.getRetryCount(),
                job.getErrorCode(),
                job.getErrorMessage(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}
