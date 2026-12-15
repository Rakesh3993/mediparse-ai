package com.mediparse.doctor.repository;

import com.mediparse.doctor.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorRepository extends JpaRepository<Doctor, UUID> {

    List<Doctor> findAllByOwnerUserIdOrderByNameAsc(UUID ownerUserId);

    Optional<Doctor> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);

    Optional<Doctor> findFirstByOwnerUserIdAndNameIgnoreCase(UUID ownerUserId, String name);
}
