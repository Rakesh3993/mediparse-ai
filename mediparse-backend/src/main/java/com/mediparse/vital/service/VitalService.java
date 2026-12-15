package com.mediparse.vital.service;

import com.mediparse.common.exception.BadRequestException;
import com.mediparse.common.response.PagedResponse;
import com.mediparse.patient.service.PatientService;
import com.mediparse.vital.dto.VitalCreateRequest;
import com.mediparse.vital.dto.VitalResponse;
import com.mediparse.vital.entity.Vital;
import com.mediparse.vital.entity.VitalSource;
import com.mediparse.vital.entity.VitalType;
import com.mediparse.vital.repository.VitalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VitalService {

    private final VitalRepository vitalRepository;
    private final PatientService patientService;

    @Transactional
    public VitalResponse createManualVital(UUID ownerUserId, VitalCreateRequest request) {
        patientService.validateOwnership(ownerUserId, request.patientId());
        if (request.value() == null && request.systolicValue() == null && request.diastolicValue() == null) {
            throw new BadRequestException("VITAL_VALUE_REQUIRED", "A vital value or systolic/diastolic reading is required");
        }

        Vital vital = Vital.builder()
                .ownerUserId(ownerUserId)
                .patientId(request.patientId())
                .vitalType(request.vitalType())
                .value(request.value())
                .unit(request.unit())
                .systolicValue(request.systolicValue())
                .diastolicValue(request.diastolicValue())
                .measurementDate(request.measurementDate() != null ? request.measurementDate() : Instant.now())
                .source(VitalSource.MANUAL)
                .build();
        return VitalResponse.from(vitalRepository.save(vital));
    }

    @Transactional(readOnly = true)
    public PagedResponse<VitalResponse> listVitals(
            UUID ownerUserId,
            UUID patientId,
            VitalType vitalType,
            Pageable pageable
    ) {
        Page<VitalResponse> page;
        if (patientId != null && vitalType != null) {
            patientService.validateOwnership(ownerUserId, patientId);
            page = vitalRepository
                    .findAllByOwnerUserIdAndPatientIdAndVitalTypeOrderByMeasurementDateDescCreatedAtDesc(
                            ownerUserId, patientId, vitalType, pageable)
                    .map(VitalResponse::from);
        } else if (patientId != null) {
            patientService.validateOwnership(ownerUserId, patientId);
            page = vitalRepository
                    .findAllByOwnerUserIdAndPatientIdOrderByMeasurementDateDescCreatedAtDesc(
                            ownerUserId, patientId, pageable)
                    .map(VitalResponse::from);
        } else {
            page = vitalRepository
                    .findAllByOwnerUserIdOrderByMeasurementDateDescCreatedAtDesc(ownerUserId, pageable)
                    .map(VitalResponse::from);
        }
        return PagedResponse.from(page);
    }
}
