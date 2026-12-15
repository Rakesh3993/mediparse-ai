package com.mediparse.extraction.repository;

import com.mediparse.extraction.entity.ExtractionDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExtractionDraftRepository extends JpaRepository<ExtractionDraft, UUID> {

    Optional<ExtractionDraft> findByDocumentIdAndOwnerUserId(UUID documentId, UUID ownerUserId);
}
