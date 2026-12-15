package com.mediparse.diagnosis.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.diagnosis.dto.DiagnosisResponse;
import com.mediparse.diagnosis.service.DiagnosisService;
import com.mediparse.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Diagnoses", description = "Confirmed diagnosis records")
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    @GetMapping("/patients/{patientId}/diagnoses")
    @Operation(summary = "List confirmed diagnoses for a patient")
    public ResponseEntity<ApiResponse<List<DiagnosisResponse>>> listByPatient(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(diagnosisService.listByPatient(principal.getUserId(), patientId)));
    }
}
