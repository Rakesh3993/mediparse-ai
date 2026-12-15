package com.mediparse.extraction.repository;

import com.mediparse.extraction.entity.ExtractionJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExtractionJobRepository extends JpaRepository<ExtractionJob, UUID> {

    Optional<ExtractionJob> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);

    Optional<ExtractionJob> findTopByDocumentIdAndOwnerUserIdOrderByCreatedAtDesc(UUID documentId, UUID ownerUserId);

    Optional<ExtractionJob> findByExternalJobId(String externalJobId);
}
