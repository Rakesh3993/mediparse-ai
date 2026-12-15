package com.mediparse.document.dto;

import com.mediparse.document.entity.DocumentType;
import com.mediparse.document.entity.ProcessingStatus;
import com.mediparse.extraction.entity.ExtractionJobStatus;

import java.time.Instant;
import java.util.UUID;

public record DocumentUploadResponse(
        UUID documentId,
        UUID extractionJobId,
        DocumentType documentType,
        ProcessingStatus processingStatus,
        ExtractionJobStatus jobStatus,
        Instant uploadedAt
) {
}
