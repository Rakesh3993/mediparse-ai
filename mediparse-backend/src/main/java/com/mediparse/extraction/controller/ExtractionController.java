package com.mediparse.extraction.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.extraction.dto.ConfirmExtractionRequest;
import com.mediparse.extraction.dto.ConfirmExtractionResponse;
import com.mediparse.extraction.dto.ExtractionJobResponse;
import com.mediparse.extraction.dto.ExtractionReviewResponse;
import com.mediparse.extraction.service.ExtractionConfirmationService;
import com.mediparse.extraction.service.ExtractionOrchestratorService;
import com.mediparse.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Extraction", description = "Extraction job status, draft review, and confirmation")
public class ExtractionController {

    private final ExtractionOrchestratorService orchestratorService;
    private final ExtractionConfirmationService confirmationService;

    @GetMapping("/documents/{documentId}/extraction")
    @Operation(summary = "Get extraction draft and patient matching suggestions for a document")
    public ResponseEntity<ApiResponse<ExtractionReviewResponse>> getDocumentExtraction(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID documentId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                orchestratorService.getDocumentExtraction(principal.getUserId(), documentId)
        ));
    }

    @GetMapping("/extraction-jobs/{jobId}")
    @Operation(summary = "Get status of an extraction job")
    public ResponseEntity<ApiResponse<ExtractionJobResponse>> getJobStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID jobId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                orchestratorService.getJobStatus(principal.getUserId(), jobId)
        ));
    }

    @PostMapping("/documents/{documentId}/confirm")
    @Operation(summary = "Confirm extracted medical data and persist confirmed medical records")
    public ResponseEntity<ApiResponse<ConfirmExtractionResponse>> confirmDocumentExtraction(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID documentId,
            @Valid @RequestBody ConfirmExtractionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Extraction confirmed and saved",
                confirmationService.confirmExtraction(principal.getUserId(), documentId, request)
        ));
    }
}
