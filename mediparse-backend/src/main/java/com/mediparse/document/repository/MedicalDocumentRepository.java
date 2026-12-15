package com.mediparse.document.repository;

import com.mediparse.document.entity.DocumentType;
import com.mediparse.document.entity.MedicalDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MedicalDocumentRepository extends JpaRepository<MedicalDocument, UUID> {

    Page<MedicalDocument> findAllByOwnerUserIdOrderByUploadedAtDesc(UUID ownerUserId, Pageable pageable);

    Page<MedicalDocument> findAllByOwnerUserIdAndPatientIdOrderByUploadedAtDesc(
            UUID ownerUserId,
            UUID patientId,
            Pageable pageable
    );

    Page<MedicalDocument> findAllByOwnerUserIdAndDocumentTypeOrderByUploadedAtDesc(
            UUID ownerUserId,
            DocumentType documentType,
            Pageable pageable
    );

    Optional<MedicalDocument> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
