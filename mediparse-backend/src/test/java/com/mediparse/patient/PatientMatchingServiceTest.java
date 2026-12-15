package com.mediparse.patient;

import com.mediparse.extraction.entity.PatientMatchStatus;
import com.mediparse.patient.dto.PatientMatchResult;
import com.mediparse.patient.entity.Patient;
import com.mediparse.patient.repository.PatientRepository;
import com.mediparse.patient.service.PatientMatchingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PatientMatchingServiceTest {

    private List<Patient> stubbedPatients = List.of();
    private PatientMatchingService matchingService;
    private UUID userId;

    @BeforeEach
    void setUp() {
        PatientRepository stubRepo = (PatientRepository) Proxy.newProxyInstance(
                PatientRepository.class.getClassLoader(),
                new Class<?>[]{PatientRepository.class},
                (proxy, method, args) -> {
                    if ("findAllByOwnerUserIdOrderByFullNameAsc".equals(method.getName())) {
                        return stubbedPatients;
                    }
                    throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                }
        );
        matchingService = new PatientMatchingService(stubRepo);
        userId = UUID.randomUUID();
    }

    @Test
    void exactMatchSuggestsProfile() {
        Patient alice = Patient.builder().id(UUID.randomUUID()).ownerUserId(userId).fullName("Alice Johnson").build();
        stubbedPatients = List.of(alice);

        PatientMatchResult result = matchingService.matchPatient(userId, "Ms. Alice Johnson", 0.95);

        assertThat(result.status()).isEqualTo(PatientMatchStatus.EXACT_MATCH);
        assertThat(result.suggestedPatientId()).isEqualTo(alice.getId());
    }

    @Test
    void missingNameReturnsMissingStatus() {
        Patient alice = Patient.builder().id(UUID.randomUUID()).ownerUserId(userId).fullName("Alice Johnson").build();
        stubbedPatients = List.of(alice);

        PatientMatchResult result = matchingService.matchPatient(userId, "  ", null);

        assertThat(result.status()).isEqualTo(PatientMatchStatus.MISSING_NAME);
        assertThat(result.suggestedPatientId()).isNull();
        assertThat(result.candidates()).hasSize(1);
    }

    @Test
    void multipleSimilarMatchesReturnCandidates() {
        Patient p1 = Patient.builder().id(UUID.randomUUID()).ownerUserId(userId).fullName("Rahul Sharma").build();
        Patient p2 = Patient.builder().id(UUID.randomUUID()).ownerUserId(userId).fullName("Priya Sharma").build();
        stubbedPatients = List.of(p1, p2);

        PatientMatchResult result = matchingService.matchPatient(userId, "Sharma", 0.90);

        assertThat(result.status()).isEqualTo(PatientMatchStatus.MULTIPLE_MATCHES);
        assertThat(result.suggestedPatientId()).isNull();
        assertThat(result.candidates()).hasSize(2);
    }

    @Test
    void uncertainOrLowConfidenceNameDoesNotAutoAssociate() {
        Patient p1 = Patient.builder().id(UUID.randomUUID()).ownerUserId(userId).fullName("Alice Johnson").build();
        stubbedPatients = List.of(p1);

        PatientMatchResult result = matchingService.matchPatient(userId, "Alice Johnson", 0.40);

        assertThat(result.status()).isEqualTo(PatientMatchStatus.UNCERTAIN_MATCH);
        assertThat(result.suggestedPatientId()).isNull();
    }
}
