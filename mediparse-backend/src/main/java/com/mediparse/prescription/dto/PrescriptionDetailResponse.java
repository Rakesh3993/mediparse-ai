package com.mediparse.prescription.dto;

import com.mediparse.diagnosis.dto.DiagnosisResponse;
import com.mediparse.doctor.dto.DoctorResponse;
import com.mediparse.hospital.dto.HospitalResponse;
import com.mediparse.investigation.dto.InvestigationResponse;
import com.mediparse.medication.dto.MedicationResponse;

import java.util.List;

public record PrescriptionDetailResponse(
        PrescriptionResponse prescription,
        DoctorResponse doctor,
        HospitalResponse hospital,
        List<MedicationResponse> medications,
        List<DiagnosisResponse> diagnoses,
        List<InvestigationResponse> investigations
) {
}
