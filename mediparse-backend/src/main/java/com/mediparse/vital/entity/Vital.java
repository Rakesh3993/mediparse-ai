package com.mediparse.vital.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vitals")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vital {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 36, nullable = false, updatable = false)
    private UUID id;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "owner_user_id", length = 36, nullable = false)
    private UUID ownerUserId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "document_id", length = 36)
    private UUID documentId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "patient_id", length = 36, nullable = false)
    private UUID patientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vital_type", nullable = false, length = 40)
    private VitalType vitalType;

    @Column(name = "vital_value", precision = 10, scale = 2)
    private BigDecimal value;

    @Column(length = 30)
    private String unit;

    @Column(name = "systolic_value", precision = 10, scale = 2)
    private BigDecimal systolicValue;

    @Column(name = "diastolic_value", precision = 10, scale = 2)
    private BigDecimal diastolicValue;

    @Column(name = "measurement_date")
    private Instant measurementDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private VitalSource source;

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
