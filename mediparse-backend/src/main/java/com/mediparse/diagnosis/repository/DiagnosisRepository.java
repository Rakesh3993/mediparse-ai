package com.mediparse.diagnosis.repository;

import com.mediparse.diagnosis.entity.Diagnosis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DiagnosisRepository extends JpaRepository<Diagnosis, UUID> {

    List<Diagnosis> findAllByOwnerUserIdAndPatientIdOrderByCreatedAtDesc(UUID ownerUserId, UUID patientId);

    List<Diagnosis> findAllByPrescriptionIdAndOwnerUserId(UUID prescriptionId, UUID ownerUserId);
}
