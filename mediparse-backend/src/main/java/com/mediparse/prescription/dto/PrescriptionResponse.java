package com.mediparse.prescription.dto;

import com.mediparse.prescription.entity.ConfirmationStatus;
import com.mediparse.prescription.entity.Prescription;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PrescriptionResponse(
        UUID id,
        UUID documentId,
        UUID patientId,
        UUID doctorId,
        UUID hospitalId,
        LocalDate prescriptionDate,
        String diagnosisSummary,
        String chiefComplaints,
        String clinicalNotes,
        String advice,
        LocalDate followUpDate,
        ConfirmationStatus confirmationStatus,
        Instant createdAt
) {
    public static PrescriptionResponse from(Prescription p) {
        return new PrescriptionResponse(
                p.getId(),
                p.getDocumentId(),
                p.getPatientId(),
                p.getDoctorId(),
                p.getHospitalId(),
                p.getPrescriptionDate(),
                p.getDiagnosisSummary(),
                p.getChiefComplaints(),
                p.getClinicalNotes(),
                p.getAdvice(),
                p.getFollowUpDate(),
                p.getConfirmationStatus(),
                p.getCreatedAt()
        );
    }
}
