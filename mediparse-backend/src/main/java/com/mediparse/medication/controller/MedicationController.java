package com.mediparse.medication.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.medication.dto.MedicationResponse;
import com.mediparse.medication.service.MedicationService;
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
@Tag(name = "Medications", description = "Confirmed medication records")
public class MedicationController {

    private final MedicationService medicationService;

    @GetMapping("/medications")
    @Operation(summary = "List confirmed medications for the authenticated user")
    public ResponseEntity<ApiResponse<PagedResponse<MedicationResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) UUID patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(medicationService.listMedications(
                principal.getUserId(),
                patientId,
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)))
        )));
    }

    @GetMapping("/patients/{patientId}/medications")
    @Operation(summary = "List confirmed medications for a specific patient")
    public ResponseEntity<ApiResponse<PagedResponse<MedicationResponse>>> listByPatient(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(medicationService.listMedications(
                principal.getUserId(),
                patientId,
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)))
        )));
    }
}
