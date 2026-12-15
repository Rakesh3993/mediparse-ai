package com.mediparse.medication.service;

import com.mediparse.common.response.PagedResponse;
import com.mediparse.medication.dto.MedicationResponse;
import com.mediparse.medication.repository.MedicationRepository;
import com.mediparse.patient.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MedicationService {

    private final MedicationRepository medicationRepository;
    private final PatientService patientService;

    @Transactional(readOnly = true)
    public PagedResponse<MedicationResponse> listMedications(UUID ownerUserId, UUID patientId, Pageable pageable) {
        Page<MedicationResponse> page;
        if (patientId != null) {
            patientService.validateOwnership(ownerUserId, patientId);
            page = medicationRepository
                    .findAllByOwnerUserIdAndPatientIdOrderByCreatedAtDesc(ownerUserId, patientId, pageable)
                    .map(MedicationResponse::from);
        } else {
            page = medicationRepository
                    .findAllByOwnerUserIdOrderByCreatedAtDesc(ownerUserId, pageable)
                    .map(MedicationResponse::from);
        }
        return PagedResponse.from(page);
    }
}
