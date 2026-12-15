package com.mediparse.extraction.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "extraction_drafts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExtractionDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 36, nullable = false, updatable = false)
    private UUID id;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "document_id", length = 36, nullable = false, unique = true)
    private UUID documentId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "extraction_job_id", length = 36, nullable = false)
    private UUID extractionJobId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "owner_user_id", length = 36, nullable = false)
    private UUID ownerUserId;

    @Column(name = "raw_payload_json", nullable = false, length = 15000)
    private String rawPayloadJson;

    @Column(name = "extracted_patient_name", length = 150)
    private String extractedPatientName;

    @Enumerated(EnumType.STRING)
    @Column(name = "patient_match_status", nullable = false, length = 40)
    private PatientMatchStatus patientMatchStatus;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "suggested_patient_id", length = 36)
    private UUID suggestedPatientId;

    @Column(nullable = false)
    @Builder.Default
    private boolean confirmed = false;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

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
