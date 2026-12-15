package com.mediparse.medication.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "medications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Medication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 36, nullable = false, updatable = false)
    private UUID id;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "owner_user_id", length = 36, nullable = false)
    private UUID ownerUserId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "prescription_id", length = 36, nullable = false)
    private UUID prescriptionId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "patient_id", length = 36, nullable = false)
    private UUID patientId;

    @Column(name = "original_extracted_name", length = 255)
    private String originalExtractedName;

    @Column(name = "normalized_name", nullable = false, length = 255)
    private String normalizedName;

    @Column(name = "brand_name", length = 255)
    private String brandName;

    @Column(name = "generic_name", length = 255)
    private String genericName;

    @Column(length = 100)
    private String strength;

    @Column(name = "dosage_form", length = 100)
    private String dosageForm;

    @Column(length = 100)
    private String route;

    @Column(length = 100)
    private String dosage;

    @Column(length = 100)
    private String frequency;

    @Column(length = 100)
    private String duration;

    @Column(length = 100)
    private String quantity;

    @Column(length = 100)
    private String timing;

    @Column(name = "food_instruction", length = 100)
    private String foodInstruction;

    @Column(name = "special_instructions", length = 2000)
    private String specialInstructions;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
