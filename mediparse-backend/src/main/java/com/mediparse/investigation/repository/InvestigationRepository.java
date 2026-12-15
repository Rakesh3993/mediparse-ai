package com.mediparse.investigation.repository;

import com.mediparse.investigation.entity.Investigation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InvestigationRepository extends JpaRepository<Investigation, UUID> {

    List<Investigation> findAllByOwnerUserIdAndPatientIdOrderByCreatedAtDesc(UUID ownerUserId, UUID patientId);

    List<Investigation> findAllByPrescriptionIdAndOwnerUserId(UUID prescriptionId, UUID ownerUserId);
}
