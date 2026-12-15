package com.mediparse.investigation.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.investigation.dto.InvestigationResponse;
import com.mediparse.investigation.service.InvestigationService;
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
@Tag(name = "Investigations", description = "Confirmed investigation records")
public class InvestigationController {

    private final InvestigationService investigationService;

    @GetMapping("/patients/{patientId}/investigations")
    @Operation(summary = "List confirmed investigations for a patient")
    public ResponseEntity<ApiResponse<List<InvestigationResponse>>> listByPatient(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                investigationService.listByPatient(principal.getUserId(), patientId)
        ));
    }
}
