package com.mediparse.medication.dto;

import com.mediparse.medication.entity.Medication;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record MedicationResponse(
        UUID id,
        UUID prescriptionId,
        UUID patientId,
        String originalExtractedName,
        String normalizedName,
        String brandName,
        String genericName,
        String strength,
        String dosageForm,
        String route,
        String dosage,
        String frequency,
        String duration,
        String quantity,
        String timing,
        String foodInstruction,
        String specialInstructions,
        LocalDate startDate,
        LocalDate endDate,
        Instant createdAt
) {
    public static MedicationResponse from(Medication m) {
        return new MedicationResponse(
                m.getId(),
                m.getPrescriptionId(),
                m.getPatientId(),
                m.getOriginalExtractedName(),
                m.getNormalizedName(),
                m.getBrandName(),
                m.getGenericName(),
                m.getStrength(),
                m.getDosageForm(),
                m.getRoute(),
                m.getDosage(),
                m.getFrequency(),
                m.getDuration(),
                m.getQuantity(),
                m.getTiming(),
                m.getFoodInstruction(),
                m.getSpecialInstructions(),
                m.getStartDate(),
                m.getEndDate(),
                m.getCreatedAt()
        );
    }
}
