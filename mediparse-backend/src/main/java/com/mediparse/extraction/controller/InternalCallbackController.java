package com.mediparse.extraction.controller;

import com.mediparse.common.response.ApiResponse;
import com.mediparse.config.WebClientConfig;
import com.mediparse.extraction.dto.FastApiJobStatusResponse;
import com.mediparse.extraction.service.ExtractionOrchestratorService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal/v1/callbacks")
@RequiredArgsConstructor
public class InternalCallbackController {

    private final ExtractionOrchestratorService orchestratorService;

    @PostMapping("/extraction")
    public ResponseEntity<ApiResponse<Void>> extractionCallback(
            @RequestHeader(value = WebClientConfig.INTERNAL_TOKEN_HEADER, required = false) String internalToken,
            @RequestBody FastApiJobStatusResponse payload
    ) {
        orchestratorService.handleCallback(internalToken, payload);
        return ResponseEntity.ok(ApiResponse.ok("Callback processed", null));
    }
}
