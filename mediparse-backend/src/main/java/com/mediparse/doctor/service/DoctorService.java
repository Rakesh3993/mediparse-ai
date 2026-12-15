package com.mediparse.doctor.service;

import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.doctor.dto.DoctorResponse;
import com.mediparse.doctor.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;

    @Transactional(readOnly = true)
    public List<DoctorResponse> listDoctors(UUID ownerUserId) {
        return doctorRepository.findAllByOwnerUserIdOrderByNameAsc(ownerUserId)
                .stream()
                .map(DoctorResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse getDoctor(UUID ownerUserId, UUID doctorId) {
        return doctorRepository.findByIdAndOwnerUserId(doctorId, ownerUserId)
                .map(DoctorResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));
    }
}
