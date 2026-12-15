package com.mediparse.extraction.dto;

import java.util.UUID;

public record FastApiSubmitRequest(
        UUID jobId,
        UUID documentId,
        String idempotencyKey,
        String documentType,
        String fileType,
        String filePath,
        String originalFileName
) {
}
