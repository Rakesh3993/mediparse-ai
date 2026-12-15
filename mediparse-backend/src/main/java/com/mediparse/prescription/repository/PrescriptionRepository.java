package com.mediparse.prescription.repository;

import com.mediparse.prescription.entity.Prescription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {

    Page<Prescription> findAllByOwnerUserIdOrderByPrescriptionDateDescCreatedAtDesc(UUID ownerUserId, Pageable pageable);

    Page<Prescription> findAllByOwnerUserIdAndPatientIdOrderByPrescriptionDateDescCreatedAtDesc(
            UUID ownerUserId,
            UUID patientId,
            Pageable pageable
    );

    Optional<Prescription> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
