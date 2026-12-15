package com.mediparse.vital.dto;

import com.mediparse.vital.entity.VitalType;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record VitalCreateRequest(
        @NotNull(message = "Patient ID is required")
        UUID patientId,

        @NotNull(message = "Vital type is required")
        VitalType vitalType,

        BigDecimal value,
        String unit,
        BigDecimal systolicValue,
        BigDecimal diastolicValue,
        Instant measurementDate
) {
}
