package com.mediparse.document.dto;

import com.mediparse.document.entity.DocumentType;
import com.mediparse.document.entity.MedicalDocument;
import com.mediparse.document.entity.ProcessingStatus;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        UUID patientId,
        String originalFileName,
        String fileType,
        long fileSize,
        DocumentType documentType,
        ProcessingStatus processingStatus,
        Instant uploadedAt,
        Instant updatedAt
) {
    public static DocumentResponse from(MedicalDocument doc) {
        return new DocumentResponse(
                doc.getId(),
                doc.getPatientId(),
                doc.getOriginalFileName(),
                doc.getFileType(),
                doc.getFileSize(),
                doc.getDocumentType(),
                doc.getProcessingStatus(),
                doc.getUploadedAt(),
                doc.getUpdatedAt()
        );
    }
}
