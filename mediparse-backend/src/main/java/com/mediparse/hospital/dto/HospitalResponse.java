package com.mediparse.hospital.dto;

import com.mediparse.hospital.entity.Hospital;

import java.time.Instant;
import java.util.UUID;

public record HospitalResponse(
        UUID id,
        String name,
        String address,
        String city,
        String state,
        String country,
        String pinCode,
        String phoneNumber,
        String email,
        String website,
        Instant createdAt
) {
    public static HospitalResponse from(Hospital h) {
        return new HospitalResponse(
                h.getId(),
                h.getName(),
                h.getAddress(),
                h.getCity(),
                h.getState(),
                h.getCountry(),
                h.getPinCode(),
                h.getPhoneNumber(),
                h.getEmail(),
                h.getWebsite(),
                h.getCreatedAt()
        );
    }
}
