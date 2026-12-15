package com.mediparse.vital.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.security.UserPrincipal;
import com.mediparse.vital.dto.VitalCreateRequest;
import com.mediparse.vital.dto.VitalResponse;
import com.mediparse.vital.entity.VitalType;
import com.mediparse.vital.service.VitalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Vitals", description = "Patient vital sign records")
public class VitalController {

    private final VitalService vitalService;

    @PostMapping("/vitals")
    @Operation(summary = "Record a manual vital measurement")
    public ResponseEntity<ApiResponse<VitalResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody VitalCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vital recorded", vitalService.createManualVital(principal.getUserId(), request)));
    }

    @GetMapping("/vitals")
    @Operation(summary = "List vitals for the authenticated user")
    public ResponseEntity<ApiResponse<PagedResponse<VitalResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) UUID patientId,
            @RequestParam(required = false) VitalType vitalType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(vitalService.listVitals(
                principal.getUserId(),
                patientId,
                vitalType,
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)))
        )));
    }

    @GetMapping("/patients/{patientId}/vitals")
    @Operation(summary = "List vitals for a specific patient")
    public ResponseEntity<ApiResponse<PagedResponse<VitalResponse>>> listByPatient(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId,
            @RequestParam(required = false) VitalType vitalType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(vitalService.listVitals(
                principal.getUserId(),
                patientId,
                vitalType,
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)))
        )));
    }
}
