package com.mediparse.extraction.dto;

import com.mediparse.patient.dto.PatientRequest;
import com.mediparse.prescription.entity.ConfirmationStatus;
import com.mediparse.vital.entity.VitalType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ConfirmExtractionRequest(
        UUID selectedPatientId,
        @Valid PatientRequest newPatient,
        @Valid PatientRequest updatePatientInfo,
        boolean confirmProfileSwitch,
        DoctorConfirmDto doctor,
        HospitalConfirmDto hospital,
        PrescriptionConfirmDto prescription,
        List<@Valid MedicineConfirmDto> medicines,
        List<@Valid VitalConfirmDto> vitals,
        List<@Valid DiagnosisConfirmDto> diagnoses,
        List<@Valid InvestigationConfirmDto> investigations,
        ConfirmationStatus confirmationStatus
) {
    public ConfirmExtractionRequest {
        medicines = medicines == null ? List.of() : medicines;
        vitals = vitals == null ? List.of() : vitals;
        diagnoses = diagnoses == null ? List.of() : diagnoses;
        investigations = investigations == null ? List.of() : investigations;
    }

    public record DoctorConfirmDto(
            String name,
            String qualifications,
            String specialization,
            String registrationNumber,
            String phoneNumber,
            String email
    ) {
    }

    public record HospitalConfirmDto(
            String name,
            String address,
            String city,
            String state,
            String country,
            String pinCode,
            String phoneNumber,
            String email,
            String website
    ) {
    }

    public record PrescriptionConfirmDto(
            LocalDate prescriptionDate,
            String diagnosisSummary,
            String chiefComplaints,
            String clinicalNotes,
            String advice,
            LocalDate followUpDate
    ) {
    }

    public record MedicineConfirmDto(
            String originalExtractedName,
            @NotBlank(message = "Normalized medicine name is required")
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
            LocalDate endDate
    ) {
    }

    public record VitalConfirmDto(
            @NotNull(message = "Vital type is required")
            VitalType vitalType,
            BigDecimal value,
            String unit,
            BigDecimal systolicValue,
            BigDecimal diastolicValue,
            Instant measurementDate
    ) {
    }

    public record DiagnosisConfirmDto(
            @NotBlank(message = "Diagnosis name is required")
            String name,
            String description
    ) {
    }

    public record InvestigationConfirmDto(
            @NotBlank(message = "Investigation name is required")
            String name,
            String investigationType,
            String instructions
    ) {
    }
}
