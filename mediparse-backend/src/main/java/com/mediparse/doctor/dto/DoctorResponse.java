package com.mediparse.doctor.dto;

import com.mediparse.doctor.entity.Doctor;

import java.time.Instant;
import java.util.UUID;

public record DoctorResponse(
        UUID id,
        String name,
        String qualifications,
        String specialization,
        String registrationNumber,
        String phoneNumber,
        String email,
        Instant createdAt
) {
    public static DoctorResponse from(Doctor d) {
        return new DoctorResponse(
                d.getId(),
                d.getName(),
                d.getQualifications(),
                d.getSpecialization(),
                d.getRegistrationNumber(),
                d.getPhoneNumber(),
                d.getEmail(),
                d.getCreatedAt()
        );
    }
}
