package com.mediparse.investigation.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "investigations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Investigation {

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

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "investigation_type", length = 100)
    private String investigationType;

    @Column(length = 2000)
    private String instructions;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
