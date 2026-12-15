package com.mediparse.extraction.client;

import com.mediparse.common.exception.ExternalServiceException;
import com.mediparse.extraction.dto.FastApiJobStatusResponse;
import com.mediparse.extraction.dto.FastApiSubmitRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Component
public class FastApiExtractionClient {

    private final WebClient aiServiceWebClient;
    private final long timeoutMs;
    private final int maxRetries;
    private final long retryBackoffMs;

    public FastApiExtractionClient(
            WebClient aiServiceWebClient,
            @Value("${mediparse.ai-service.timeout-ms:30000}") long timeoutMs,
            @Value("${mediparse.ai-service.max-retries:3}") int maxRetries,
            @Value("${mediparse.ai-service.retry-backoff-ms:1000}") long retryBackoffMs
    ) {
        this.aiServiceWebClient = aiServiceWebClient;
        this.timeoutMs = timeoutMs;
        this.maxRetries = maxRetries;
        this.retryBackoffMs = retryBackoffMs;
    }

    public FastApiJobStatusResponse submitExtraction(FastApiSubmitRequest request) {
        try {
            return aiServiceWebClient.post()
                    .uri("/internal/v1/extractions")
                    .header("Idempotency-Key", request.idempotencyKey())
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, response ->
                            response.bodyToMono(String.class).defaultIfEmpty("")
                                    .flatMap(body -> Mono.error(new ExternalServiceException(
                                            "AI service rejected extraction request: " + response.statusCode() + " " + body))))
                    .bodyToMono(FastApiJobStatusResponse.class)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .retryWhen(Retry.backoff(maxRetries, Duration.ofMillis(retryBackoffMs))
                            .filter(this::isRetryable)
                            .doBeforeRetry(signal -> log.warn(
                                    "Retrying FastAPI submitExtraction (attempt {}/{}): {}",
                                    signal.totalRetries() + 1,
                                    maxRetries,
                                    signal.failure().getMessage())))
                    .block();
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to submit extraction to AI service: " + ex.getMessage(), ex);
        }
    }

    public FastApiJobStatusResponse getExtractionStatus(String externalJobId) {
        try {
            return aiServiceWebClient.get()
                    .uri("/internal/v1/extractions/{jobId}", externalJobId)
                    .retrieve()
                    .bodyToMono(FastApiJobStatusResponse.class)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .retryWhen(Retry.backoff(maxRetries, Duration.ofMillis(retryBackoffMs))
                            .filter(this::isRetryable))
                    .block();
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to poll AI service job " + externalJobId + ": " + ex.getMessage(), ex);
        }
    }

    public boolean checkHealth() {
        try {
            Map<?, ?> response = aiServiceWebClient.get()
                    .uri("/health")
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();
            return response != null;
        } catch (Exception ex) {
            log.warn("AI service health check failed: {}", ex.getMessage());
            return false;
        }
    }

    private boolean isRetryable(Throwable throwable) {
        if (throwable instanceof WebClientRequestException) {
            return true;
        }
        if (throwable instanceof WebClientResponseException responseEx) {
            return responseEx.getStatusCode().is5xxServerError();
        }
        return false;
    }
}
