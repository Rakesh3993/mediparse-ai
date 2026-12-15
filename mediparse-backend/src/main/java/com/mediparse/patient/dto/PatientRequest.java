package com.mediparse.patient.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientRequest(
        @NotBlank(message = "Patient full name is required")
        @Size(max = 150, message = "Full name must not exceed 150 characters")
        String fullName,

        LocalDate dateOfBirth,

        @Min(value = 0, message = "Age cannot be negative")
        @Max(value = 150, message = "Age must be realistic")
        Integer age,

        @Size(max = 20, message = "Gender must not exceed 20 characters")
        String gender,

        @Size(max = 30, message = "Phone number must not exceed 30 characters")
        String phoneNumber,

        String address,

        @Size(max = 100, message = "Patient identifier must not exceed 100 characters")
        String patientIdentifier
) {
}
