package com.ruraledu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.exception.ApiException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Lightweight HTTP client for the Google Gemini generateContent REST API
 * with automatic retry for transient 429/503 capacity spikes.
 */
@Component
public class GeminiClient {

    private static final int MAX_ATTEMPTS = 3;
    private static final long DEFAULT_BACKOFF_MS = 800L;

    private final String apiKey;
    private final String model;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final long initialBackoffMs;

    @Autowired
    public GeminiClient(
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.model:gemini-3.5-flash-lite}") String model,
            @Value("${app.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            ObjectMapper objectMapper) {
        this.apiKey = normalizeConfigValue(apiKey);
        this.model = normalizeConfigValue(model);
        this.objectMapper = objectMapper;
        this.initialBackoffMs = DEFAULT_BACKOFF_MS;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(45));

        this.restClient = RestClient.builder()
                .baseUrl(normalizeConfigValue(baseUrl))
                .requestFactory(factory)
                .build();
    }

    GeminiClient(String apiKey, String model, RestClient restClient, ObjectMapper objectMapper) {
        this(apiKey, model, restClient, objectMapper, 0L);
    }

    GeminiClient(
            String apiKey,
            String model,
            RestClient restClient,
            ObjectMapper objectMapper,
            long initialBackoffMs) {
        this.apiKey = normalizeConfigValue(apiKey);
        this.model = normalizeConfigValue(model);
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.initialBackoffMs = Math.max(0L, initialBackoffMs);
    }

    public boolean isConfigured() {
        return !apiKey.isBlank() && !"your-google-gemini-api-key".equals(apiKey);
    }

    public String generateJsonContent(String prompt) {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Gemini API key is not configured.");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contents", List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", prompt))
        )));
        body.put("generationConfig", Map.of(
                "temperature", 0.4,
                "responseMimeType", "application/json"
        ));

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            AttemptResult result = executeOnce(body);
            if (!result.retryable() || attempt == MAX_ATTEMPTS) {
                if (result.error() != null) {
                    throw result.error();
                }
                return result.content();
            }
            sleepBeforeRetry(attempt);
        }

        throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to receive response from Gemini API.");
    }

    private AttemptResult executeOnce(Map<String, Object> body) {
        try {
            return restClient.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .accept(MediaType.APPLICATION_JSON)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, response) -> {
                        HttpStatusCode status = response.getStatusCode();
                        byte[] rawBytes = response.getBody().readAllBytes();
                        String rawText = new String(rawBytes, StandardCharsets.UTF_8);

                        if (status.isError()) {
                            int code = status.value();
                            String detail = extractApiErrorMessage(rawText);
                            String suffix = detail.isBlank() ? "" : " (" + detail + ")";
                            HttpStatus mappedStatus = isTransientStatus(code)
                                    ? HttpStatus.SERVICE_UNAVAILABLE
                                    : HttpStatus.BAD_GATEWAY;
                            ApiException ex = new ApiException(
                                    mappedStatus,
                                    "Gemini API returned HTTP " + code + suffix + ".");
                            return new AttemptResult(null, ex, isTransientStatus(code));
                        }
                        return new AttemptResult(extractCandidateText(rawText), null, false);
                    });
        } catch (ApiException ex) {
            return new AttemptResult(null, ex, false);
        } catch (RestClientException ex) {
            return new AttemptResult(
                    null,
                    new ApiException(HttpStatus.BAD_GATEWAY, "Could not reach Gemini API: " + ex.getMessage()),
                    true);
        }
    }

    private static boolean isTransientStatus(int statusCode) {
        return statusCode == 429 || statusCode == 503 || statusCode == 504;
    }

    private void sleepBeforeRetry(int attempt) {
        if (initialBackoffMs <= 0) {
            return;
        }
        try {
            Thread.sleep(initialBackoffMs * attempt);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private String extractCandidateText(String rawResponse) {
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Gemini API returned an empty response.");
            }
            return stripCodeFences(textNode.asText());
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to parse Gemini API response.");
        }
    }

    private String extractApiErrorMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String msg = root.path("error").path("message").asText("").trim();
            if (!msg.isEmpty()) {
                return msg.length() > 180 ? msg.substring(0, 180) + "..." : msg;
            }
        } catch (Exception ignored) {
            // Fall back to sanitized plain-text snippet if upstream returned non-JSON.
        }
        String singleLine = responseBody.replaceAll("\\s+", " ").trim();
        return singleLine.length() > 140 ? singleLine.substring(0, 140) + "..." : singleLine;
    }

    static String normalizeConfigValue(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
            return trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed;
    }

    static String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private record AttemptResult(String content, ApiException error, boolean retryable) {
    }
}
