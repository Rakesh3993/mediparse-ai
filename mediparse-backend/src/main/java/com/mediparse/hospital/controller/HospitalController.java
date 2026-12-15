package com.mediparse.hospital.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.hospital.dto.HospitalResponse;
import com.mediparse.hospital.service.HospitalService;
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
@RequestMapping("/api/v1/hospitals")
@RequiredArgsConstructor
@Tag(name = "Hospitals", description = "Confirmed hospital/clinic records")
public class HospitalController {

    private final HospitalService hospitalService;

    @GetMapping
    @Operation(summary = "List all hospitals for the authenticated user")
    public ResponseEntity<ApiResponse<List<HospitalResponse>>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(hospitalService.listHospitals(principal.getUserId())));
    }

    @GetMapping("/{hospitalId}")
    @Operation(summary = "Get hospital details by ID")
    public ResponseEntity<ApiResponse<HospitalResponse>> get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID hospitalId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(hospitalService.getHospital(principal.getUserId(), hospitalId)));
    }
}
