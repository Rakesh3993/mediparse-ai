package com.mediparse.vital.dto;

import com.mediparse.vital.entity.Vital;
import com.mediparse.vital.entity.VitalSource;
import com.mediparse.vital.entity.VitalType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record VitalResponse(
        UUID id,
        UUID documentId,
        UUID patientId,
        VitalType vitalType,
        BigDecimal value,
        String unit,
        BigDecimal systolicValue,
        BigDecimal diastolicValue,
        Instant measurementDate,
        VitalSource source,
        Instant createdAt
) {
    public static VitalResponse from(Vital v) {
        return new VitalResponse(
                v.getId(),
                v.getDocumentId(),
                v.getPatientId(),
                v.getVitalType(),
                v.getValue(),
                v.getUnit(),
                v.getSystolicValue(),
                v.getDiastolicValue(),
                v.getMeasurementDate(),
                v.getSource(),
                v.getCreatedAt()
        );
    }
}
