package com.mediparse.hospital.repository;

import com.mediparse.hospital.entity.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HospitalRepository extends JpaRepository<Hospital, UUID> {

    List<Hospital> findAllByOwnerUserIdOrderByNameAsc(UUID ownerUserId);

    Optional<Hospital> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);

    Optional<Hospital> findFirstByOwnerUserIdAndNameIgnoreCase(UUID ownerUserId, String name);
}
