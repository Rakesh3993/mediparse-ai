package com.mediparse.diagnosis.service;

import com.mediparse.diagnosis.dto.DiagnosisResponse;
import com.mediparse.diagnosis.repository.DiagnosisRepository;
import com.mediparse.patient.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiagnosisService {

    private final DiagnosisRepository diagnosisRepository;
    private final PatientService patientService;

    @Transactional(readOnly = true)
    public List<DiagnosisResponse> listByPatient(UUID ownerUserId, UUID patientId) {
        patientService.validateOwnership(ownerUserId, patientId);
        return diagnosisRepository.findAllByOwnerUserIdAndPatientIdOrderByCreatedAtDesc(ownerUserId, patientId)
                .stream()
                .map(DiagnosisResponse::from)
                .toList();
    }
}
