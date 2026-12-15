package com.mediparse.investigation.service;

import com.mediparse.investigation.dto.InvestigationResponse;
import com.mediparse.investigation.repository.InvestigationRepository;
import com.mediparse.patient.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvestigationService {

    private final InvestigationRepository investigationRepository;
    private final PatientService patientService;

    @Transactional(readOnly = true)
    public List<InvestigationResponse> listByPatient(UUID ownerUserId, UUID patientId) {
        patientService.validateOwnership(ownerUserId, patientId);
        return investigationRepository.findAllByOwnerUserIdAndPatientIdOrderByCreatedAtDesc(ownerUserId, patientId)
                .stream()
                .map(InvestigationResponse::from)
                .toList();
    }
}
