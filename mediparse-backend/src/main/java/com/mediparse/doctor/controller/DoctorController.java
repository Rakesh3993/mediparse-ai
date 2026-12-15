package com.mediparse.doctor.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.doctor.dto.DoctorResponse;
import com.mediparse.doctor.service.DoctorService;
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
@RequestMapping("/api/v1/doctors")
@RequiredArgsConstructor
@Tag(name = "Doctors", description = "Confirmed doctor records")
public class DoctorController {

    private final DoctorService doctorService;

    @GetMapping
    @Operation(summary = "List all doctors for the authenticated user")
    public ResponseEntity<ApiResponse<List<DoctorResponse>>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.listDoctors(principal.getUserId())));
    }

    @GetMapping("/{doctorId}")
    @Operation(summary = "Get doctor details by ID")
    public ResponseEntity<ApiResponse<DoctorResponse>> get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID doctorId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.getDoctor(principal.getUserId(), doctorId)));
    }
}
