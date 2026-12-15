package com.mediparse.document.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.document.dto.DocumentResponse;
import com.mediparse.document.dto.DocumentUploadResponse;
import com.mediparse.document.entity.DocumentType;
import com.mediparse.document.service.MedicalDocumentService;
import com.mediparse.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Medical document upload, listing, and retrieval")
public class DocumentController {

    private final MedicalDocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a medical document (JPG, JPEG, PNG, PDF) and start extraction")
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "documentType", required = false) DocumentType documentType,
            @RequestParam(value = "patientId", required = false) UUID patientId
    ) {
        DocumentUploadResponse response = documentService.uploadDocument(
                principal.getUserId(),
                file,
                documentType,
                patientId
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Document uploaded and queued for extraction", response));
    }

    @GetMapping
    @Operation(summary = "List uploaded documents for the authenticated user")
    public ResponseEntity<ApiResponse<PagedResponse<DocumentResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) UUID patientId,
            @RequestParam(required = false) DocumentType documentType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        return ResponseEntity.ok(ApiResponse.ok(
                documentService.listDocuments(principal.getUserId(), patientId, documentType, pageable)
        ));
    }

    @GetMapping("/{documentId}")
    @Operation(summary = "Get metadata for a specific document")
    public ResponseEntity<ApiResponse<DocumentResponse>> get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID documentId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(documentService.getDocument(principal.getUserId(), documentId)));
    }

    @GetMapping("/{documentId}/file")
    @Operation(summary = "Download or view the stored document file")
    public ResponseEntity<Resource> downloadFile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID documentId
    ) {
        MedicalDocumentService.DocumentFileResource fileResource =
                documentService.loadDocumentFile(principal.getUserId(), documentId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileResource.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileResource.fileName() + "\"")
                .body(fileResource.resource());
    }
}
