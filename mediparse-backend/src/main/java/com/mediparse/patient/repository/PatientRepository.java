package com.mediparse.patient.repository;

import com.mediparse.patient.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    List<Patient> findAllByOwnerUserIdOrderByFullNameAsc(UUID ownerUserId);

    Optional<Patient> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);

    boolean existsByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
