package com.mediparse.patient.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.patient.dto.PatientRequest;
import com.mediparse.patient.dto.PatientResponse;
import com.mediparse.patient.service.PatientService;
import com.mediparse.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
@Tag(name = "Patients", description = "Patient profile management")
public class PatientController {

    private final PatientService patientService;

    @PostMapping
    @Operation(summary = "Create a new patient profile")
    public ResponseEntity<ApiResponse<PatientResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PatientRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Patient created", patientService.createPatient(principal.getUserId(), request)));
    }

    @GetMapping
    @Operation(summary = "List all patient profiles owned by the current user")
    public ResponseEntity<ApiResponse<List<PatientResponse>>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(patientService.listPatients(principal.getUserId())));
    }

    @GetMapping("/{patientId}")
    @Operation(summary = "Get a patient profile by ID")
    public ResponseEntity<ApiResponse<PatientResponse>> get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(patientService.getPatient(principal.getUserId(), patientId)));
    }

    @PutMapping("/{patientId}")
    @Operation(summary = "Update a patient profile")
    public ResponseEntity<ApiResponse<PatientResponse>> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID patientId,
            @Valid @RequestBody PatientRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Patient updated",
                patientService.updatePatient(principal.getUserId(), patientId, request)
        ));
    }
}
