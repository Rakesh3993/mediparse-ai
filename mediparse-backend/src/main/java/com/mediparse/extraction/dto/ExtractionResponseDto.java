package com.mediparse.extraction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ExtractionResponseDto(
        String documentClassification,
        HospitalDto hospital,
        DoctorDto doctor,
        PatientDto patient,
        PrescriptionDto prescription,
        List<MedicineDto> medicines,
        List<VitalDto> vitals,
        Double overallConfidence,
        Map<String, Object> metadata
) {
    public ExtractionResponseDto {
        medicines = medicines == null ? List.of() : medicines;
        vitals = vitals == null ? List.of() : vitals;
        metadata = metadata == null ? Map.of() : metadata;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record HospitalDto(
            String name,
            String address,
            String city,
            String state,
            String country,
            String pinCode,
            String phoneNumber,
            String email,
            String website,
            Double confidence,
            String evidence
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DoctorDto(
            String name,
            String qualifications,
            String specialization,
            String registrationNumber,
            Boolean signaturePresent,
            Double confidence,
            String evidence
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PatientDto(
            String name,
            Integer age,
            LocalDate dateOfBirth,
            String gender,
            String patientIdentifier,
            String phoneNumber,
            String address,
            Double confidence,
            String evidence
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PrescriptionDto(
            LocalDate prescriptionDate,
            List<String> diagnosis,
            List<String> chiefComplaints,
            List<String> symptoms,
            String clinicalNotes,
            String advice,
            LocalDate followUpDate,
            List<String> allergies,
            List<InvestigationDto> investigations
    ) {
        public PrescriptionDto {
            diagnosis = diagnosis == null ? List.of() : diagnosis;
            chiefComplaints = chiefComplaints == null ? List.of() : chiefComplaints;
            symptoms = symptoms == null ? List.of() : symptoms;
            allergies = allergies == null ? List.of() : allergies;
            investigations = investigations == null ? List.of() : investigations;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InvestigationDto(
            String name,
            String investigationType,
            String instructions,
            Double confidence,
            String evidence
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MedicineDto(
            String originalName,
            String normalizedName,
            String brandName,
            String genericName,
            String strength,
            String dosage,
            String dosageForm,
            String route,
            String frequency,
            String duration,
            String quantity,
            String timing,
            String foodInstruction,
            String specialInstructions,
            Double confidence,
            String evidence
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VitalDto(
            String type,
            BigDecimal value,
            String unit,
            BigDecimal systolicValue,
            BigDecimal diastolicValue,
            Instant measurementDate,
            Double confidence,
            String evidence
    ) {
    }
}
