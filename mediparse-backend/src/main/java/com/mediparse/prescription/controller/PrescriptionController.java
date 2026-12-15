package com.mediparse.prescription.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.prescription.dto.PrescriptionDetailResponse;
import com.mediparse.prescription.dto.PrescriptionResponse;
import com.mediparse.prescription.service.PrescriptionService;
import com.mediparse.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Prescriptions", description = "Confirmed prescription records")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    @GetMapping("/prescriptions")
    @Operation(summary = "List confirmed prescriptions for the authenticated user")
    public ResponseEntity<ApiResponse<PagedResponse<PrescriptionResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) UUID patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(prescriptionService.listPrescriptions(
                principal.getUserId(),
                patientId,
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)))
        )));
    }

    @GetMapping("/patients/{patientId}/prescriptions")
    @Operation(summary = "List confirmed prescriptions for a specific patient")
    public ResponseEntity<ApiResponse<PagedResponse<PrescriptionResponse>>> listByPatient(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(prescriptionService.listPrescriptions(
                principal.getUserId(),
                patientId,
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)))
        )));
    }

    @GetMapping("/prescriptions/{prescriptionId}")
    @Operation(summary = "Get full prescription details including medications, diagnoses, and investigations")
    public ResponseEntity<ApiResponse<PrescriptionDetailResponse>> getDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID prescriptionId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                prescriptionService.getPrescriptionDetail(principal.getUserId(), prescriptionId)
        ));
    }
}
