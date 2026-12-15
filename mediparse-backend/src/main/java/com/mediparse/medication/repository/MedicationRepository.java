package com.mediparse.medication.repository;

import com.mediparse.medication.entity.Medication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MedicationRepository extends JpaRepository<Medication, UUID> {

    Page<Medication> findAllByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId, Pageable pageable);

    Page<Medication> findAllByOwnerUserIdAndPatientIdOrderByCreatedAtDesc(
            UUID ownerUserId,
            UUID patientId,
            Pageable pageable
    );

    List<Medication> findAllByPrescriptionIdAndOwnerUserId(UUID prescriptionId, UUID ownerUserId);
}
