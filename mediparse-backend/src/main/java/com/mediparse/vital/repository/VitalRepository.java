package com.mediparse.vital.repository;

import com.mediparse.vital.entity.Vital;
import com.mediparse.vital.entity.VitalType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VitalRepository extends JpaRepository<Vital, UUID> {

    Page<Vital> findAllByOwnerUserIdOrderByMeasurementDateDescCreatedAtDesc(UUID ownerUserId, Pageable pageable);

    Page<Vital> findAllByOwnerUserIdAndPatientIdOrderByMeasurementDateDescCreatedAtDesc(
            UUID ownerUserId,
            UUID patientId,
            Pageable pageable
    );

    Page<Vital> findAllByOwnerUserIdAndPatientIdAndVitalTypeOrderByMeasurementDateDescCreatedAtDesc(
            UUID ownerUserId,
            UUID patientId,
            VitalType vitalType,
            Pageable pageable
    );
}
