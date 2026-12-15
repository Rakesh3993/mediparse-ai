package com.mediparse.hospital.service;

import com.mediparse.common.exception.ResourceNotFoundException;
import com.mediparse.hospital.dto.HospitalResponse;
import com.mediparse.hospital.repository.HospitalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HospitalService {

    private final HospitalRepository hospitalRepository;

    @Transactional(readOnly = true)
    public List<HospitalResponse> listHospitals(UUID ownerUserId) {
        return hospitalRepository.findAllByOwnerUserIdOrderByNameAsc(ownerUserId)
                .stream()
                .map(HospitalResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public HospitalResponse getHospital(UUID ownerUserId, UUID hospitalId) {
        return hospitalRepository.findByIdAndOwnerUserId(hospitalId, ownerUserId)
                .map(HospitalResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital", hospitalId));
    }
}
