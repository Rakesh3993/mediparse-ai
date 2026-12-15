package com.mediparse.patient.service;

import com.mediparse.extraction.entity.PatientMatchStatus;
import com.mediparse.patient.dto.PatientMatchResult;
import com.mediparse.patient.dto.PatientResponse;
import com.mediparse.patient.entity.Patient;
import com.mediparse.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class PatientMatchingService {

    private static final double MIN_CERTAIN_CONFIDENCE = 0.60;

    private final PatientRepository patientRepository;

    @Transactional(readOnly = true)
    public PatientMatchResult matchPatient(UUID ownerUserId, String extractedName, Double confidence) {
        List<Patient> userPatients = patientRepository.findAllByOwnerUserIdOrderByFullNameAsc(ownerUserId);

        if (extractedName == null || extractedName.isBlank()) {
            return new PatientMatchResult(
                    PatientMatchStatus.MISSING_NAME,
                    null,
                    null,
                    userPatients.stream().map(PatientResponse::from).toList(),
                    "Patient name was not found in the document. Please select an existing patient profile or create a new one."
            );
        }

        String normalizedExtracted = normalizeName(extractedName);
        if (normalizedExtracted.length() < 3 || (confidence != null && confidence < MIN_CERTAIN_CONFIDENCE)) {
            List<PatientResponse> candidates = findSimilarPatients(normalizedExtracted, userPatients);
            return new PatientMatchResult(
                    PatientMatchStatus.UNCERTAIN_MATCH,
                    extractedName.trim(),
                    null,
                    candidates,
                    "Extracted patient name is partial or uncertain. Please select or create a patient profile manually."
            );
        }

        List<Patient> exactMatches = userPatients.stream()
                .filter(p -> normalizeName(p.getFullName()).equals(normalizedExtracted))
                .toList();

        if (exactMatches.size() == 1) {
            Patient matched = exactMatches.get(0);
            return new PatientMatchResult(
                    PatientMatchStatus.EXACT_MATCH,
                    extractedName.trim(),
                    matched.getId(),
                    List.of(PatientResponse.from(matched)),
                    "Exact patient match found. Please confirm associating this document with " + matched.getFullName() + "."
            );
        }

        if (exactMatches.size() > 1) {
            return new PatientMatchResult(
                    PatientMatchStatus.MULTIPLE_MATCHES,
                    extractedName.trim(),
                    null,
                    exactMatches.stream().map(PatientResponse::from).toList(),
                    "Multiple matching patient profiles found. Please select the intended patient."
            );
        }

        List<PatientResponse> similar = findSimilarPatients(normalizedExtracted, userPatients);
        if (!similar.isEmpty()) {
            return new PatientMatchResult(
                    PatientMatchStatus.MULTIPLE_MATCHES,
                    extractedName.trim(),
                    null,
                    similar,
                    "Similar patient profiles found. Please select a profile or create a new one."
            );
        }

        return new PatientMatchResult(
                PatientMatchStatus.NO_MATCH,
                extractedName.trim(),
                null,
                List.of(),
                "No matching patient profile found. You can create a new patient profile or select an existing one."
        );
    }

    public boolean namesMatch(String nameA, String nameB) {
        if (nameA == null || nameB == null) {
            return false;
        }
        return normalizeName(nameA).equals(normalizeName(nameB));
    }

    private List<PatientResponse> findSimilarPatients(String normalizedExtracted, List<Patient> patients) {
        Set<String> extractedTokens = new HashSet<>(Arrays.asList(normalizedExtracted.split(" ")));
        List<PatientResponse> matches = new ArrayList<>();
        for (Patient patient : patients) {
            String normalizedCandidate = normalizeName(patient.getFullName());
            if (normalizedCandidate.contains(normalizedExtracted)
                    || normalizedExtracted.contains(normalizedCandidate)
                    || hasSharedToken(extractedTokens, normalizedCandidate)) {
                matches.add(PatientResponse.from(patient));
            }
        }
        return matches;
    }

    private boolean hasSharedToken(Set<String> extractedTokens, String normalizedCandidate) {
        for (String token : normalizedCandidate.split(" ")) {
            if (token.length() >= 3 && extractedTokens.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeName(String name) {
        return name.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("^(mr|mrs|ms|dr|shri|smt)\\.?\\s+", "")
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
