package com.mediparse.extraction;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediparse.auth.dto.RegisterRequest;
import com.mediparse.config.WebClientConfig;
import com.mediparse.extraction.client.FastApiExtractionClient;
import com.mediparse.extraction.dto.ConfirmExtractionRequest;
import com.mediparse.extraction.dto.ExtractionResponseDto;
import com.mediparse.extraction.dto.FastApiJobStatusResponse;
import com.mediparse.extraction.dto.FastApiSubmitRequest;
import com.mediparse.patient.dto.PatientRequest;
import com.mediparse.vital.entity.VitalType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentExtractionWorkflowIntegrationTest {

    @TestConfiguration
    static class StubAiClientConfig {
        @Bean
        @Primary
        FastApiExtractionClient stubFastApiExtractionClient(WebClient aiServiceWebClient) {
            return new FastApiExtractionClient(aiServiceWebClient, 5000, 1, 100) {
                @Override
                public FastApiJobStatusResponse submitExtraction(FastApiSubmitRequest request) {
                    return new FastApiJobStatusResponse("ext-job-100", "PROCESSING", null, null, null);
                }
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullUploadExtractionReviewAndConfirmWorkflow() throws Exception {

        // 1. Register user
        String token = registerUser("workflow.user@example.com");
        String otherUserToken = registerUser("other.user@example.com");

        // 2. Create patient profile
        PatientRequest patientReq = new PatientRequest(
                "Alice Johnson", LocalDate.of(1992, 5, 10), null, "FEMALE", "+15550001111", "123 Main St", "P-100"
        );
        MvcResult patientRes = mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patientReq)))
                .andExpect(status().isCreated())
                .andReturn();
        UUID aliceId = UUID.fromString(
                objectMapper.readTree(patientRes.getResponse().getContentAsString()).get("data").get("id").asText()
        );

        // 3. Upload document
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file",
                "prescription.pdf",
                "application/pdf",
                "%PDF-1.4 fake-content".getBytes()
        );
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(pdfFile)
                        .param("documentType", "PRESCRIPTION")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.documentId").isNotEmpty())
                .andExpect(jsonPath("$.data.extractionJobId").isNotEmpty())
                .andReturn();

        JsonNode uploadData = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("data");
        String documentId = uploadData.get("documentId").asText();

        //Wait briefly for async submission to save externalJobId
        Thread.sleep(300);

        // 4. Simulate FastAPI callback with extracted data (including mismatched name to test switch guard)
        ExtractionResponseDto extractedDto = new ExtractionResponseDto(
                "PRESCRIPTION",
                new ExtractionResponseDto.HospitalDto("City Care Clinic", "45 Oak Ave", "Austin", "TX", "US", "78701", null, null, null, 0.92, "Header"),
                new ExtractionResponseDto.DoctorDto("Dr. Mark Lee", "MD", "Internal Medicine", "REG-9988", true, 0.95, "Footer"),
                new ExtractionResponseDto.PatientDto("Bob Johnson", 34, null, "MALE", null, null, null, 0.91, "Patient line"),
                new ExtractionResponseDto.PrescriptionDto(
                        LocalDate.of(2026, 12, 10),
                        List.of("Acute Bronchitis"),
                        List.of("Cough for 4 days"),
                        List.of("Cough", "Mild fever"),
                        "Rest and hydration",
                        "Drink warm fluids",
                        LocalDate.of(2026, 12, 17),
                        List.of(),
                        List.of(new ExtractionResponseDto.InvestigationDto("CBC", "LAB", "Fasting", 0.9, "Inv section"))
                ),
                List.of(new ExtractionResponseDto.MedicineDto(
                        "Azithral 500", "Azithromycin 500mg", "Azithral", "Azithromycin",
                        "500mg", "1 tab", "Tablet", "Oral", "OD", "5 days", "5", "Morning", "After food", null, 0.96, "Rx line 1"
                )),
                List.of(new ExtractionResponseDto.VitalDto(
                        "BLOOD_PRESSURE", null, "mmHg", new BigDecimal("120"), new BigDecimal("80"), Instant.now(), 0.94, "BP 120/80"
                )),
                0.93,
                Map.of()
        );

        FastApiJobStatusResponse callbackPayload = new FastApiJobStatusResponse(
                "ext-job-100",
                "COMPLETED",
                null,
                null,
                extractedDto
        );

        mockMvc.perform(post("/internal/v1/callbacks/extraction")
                        .header(WebClientConfig.INTERNAL_TOKEN_HEADER, "test-internal-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(callbackPayload)))
                .andExpect(status().isOk());

        // 5. Verify draft is reviewable and confirmed records are still empty
        mockMvc.perform(get("/api/v1/documents/{id}/extraction", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.confirmed").value(false))
                .andExpect(jsonPath("$.data.extractedData.medicines[0].normalizedName").value("Azithromycin 500mg"));

        mockMvc.perform(get("/api/v1/prescriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));

        // 6. Confirming with mismatched patient without confirmProfileSwitch=true fails
        ConfirmExtractionRequest unconfirmedSwitch = buildConfirmRequest(aliceId, false);
        mockMvc.perform(post("/api/v1/documents/{id}/confirm", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unconfirmedSwitch)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("PATIENT_MISMATCH_CONFIRMATION_REQUIRED"));

        // 7. Confirming with confirmProfileSwitch=true succeeds & preserves extracted patient name
        ConfirmExtractionRequest confirmedSwitch = buildConfirmRequest(aliceId, true);
        mockMvc.perform(post("/api/v1/documents/{id}/confirm", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmedSwitch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.patientId").value(aliceId.toString()))
                .andExpect(jsonPath("$.data.medicationsCount").value(1))
                .andExpect(jsonPath("$.data.vitalsCount").value(1))
                .andExpect(jsonPath("$.data.extractedPatientNamePreserved").value("Bob Johnson"));

        // 8. Verify confirmed records are persisted and isolated from other users
        mockMvc.perform(get("/api/v1/patients/{id}/prescriptions", aliceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/v1/patients/{id}/medications", aliceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/v1/patients/{id}/vitals", aliceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/v1/documents/{id}", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherUserToken))
                .andExpect(status().isNotFound());
    }

    private ConfirmExtractionRequest buildConfirmRequest(UUID patientId, boolean confirmSwitch) {
        return new ConfirmExtractionRequest(
                patientId,
                null,
                null,
                confirmSwitch,
                new ConfirmExtractionRequest.DoctorConfirmDto("Dr. Mark Lee", "MD", "Internal Medicine", "REG-9988", null, null),
                new ConfirmExtractionRequest.HospitalConfirmDto("City Care Clinic", "45 Oak Ave", "Austin", "TX", "US", "78701", null, null, null),
                new ConfirmExtractionRequest.PrescriptionConfirmDto(
                        LocalDate.of(2026, 12, 10), "Acute Bronchitis", "Cough", "Rest", "Warm fluids", LocalDate.of(2026, 12, 17)
                ),
                List.of(new ConfirmExtractionRequest.MedicineConfirmDto(
                        "Azithral 500", "Azithromycin 500mg", "Azithral", "Azithromycin",
                        "500mg", "Tablet", "Oral", "1 tab", "OD", "5 days", "5", "Morning", "After food", null, null, null
                )),
                List.of(new ConfirmExtractionRequest.VitalConfirmDto(
                        VitalType.BLOOD_PRESSURE, null, "mmHg", new BigDecimal("120"), new BigDecimal("80"), Instant.now()
                )),
                List.of(new ConfirmExtractionRequest.DiagnosisConfirmDto("Acute Bronchitis", null)),
                List.of(new ConfirmExtractionRequest.InvestigationConfirmDto("CBC", "LAB", "Fasting")),
                null
        );
    }

    private String registerUser(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(
                                "Test User", email, null, "Password123!"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();
    }
}
