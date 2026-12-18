package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiClientTest {

    @Test
    void normalizeConfigValueStripsQuotesAndWhitespace() {
        assertEquals("abc123", GeminiClient.normalizeConfigValue("  \"abc123\"  "));
        assertEquals("abc123", GeminiClient.normalizeConfigValue("'abc123'"));
        assertEquals("", GeminiClient.normalizeConfigValue(null));
    }

    @Test
    void isConfiguredRejectsBlankOrPlaceholderKey() {
        ObjectMapper mapper = new ObjectMapper();
        assertFalse(new GeminiClient("", "gemini-2.5-flash", "https://example.com", mapper).isConfigured());
        assertFalse(new GeminiClient("your-google-gemini-api-key", "gemini-2.5-flash", "https://example.com", mapper).isConfigured());
        assertTrue(new GeminiClient(" \"AIzaTestKey\" ", "gemini-2.5-flash", "https://example.com", mapper).isConfigured());
    }

    @Test
    void generateJsonContentHandlesOctetStreamContentType() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("AIzaTestKey", "gemini-2.5-flash", builder.build(), new ObjectMapper());

        String responseJson = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"explanation\\":\\"Ok\\"}"}]}}]}
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(header("x-goog-api-key", "AIzaTestKey"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_OCTET_STREAM));

        String result = client.generateJsonContent("Explain fractions");
        assertEquals("{\"explanation\":\"Ok\"}", result);
        server.verify();
    }

    @Test
    void generateJsonContentSurfacesApiErrorDetail() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("AIzaTestKey", "gemini-bad-model", builder.build(), new ObjectMapper());

        String errorJson = """
                {"error":{"code":404,"message":"models/gemini-bad-model is not found for API version v1beta"}}
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-bad-model:generateContent"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_OCTET_STREAM).body(errorJson));

        ApiException ex = assertThrows(ApiException.class, () -> client.generateJsonContent("Explain fractions"));
        assertTrue(ex.getMessage().contains("HTTP 404"));
        assertTrue(ex.getMessage().contains("models/gemini-bad-model is not found"));
        server.verify();
    }

    @Test
    void generateJsonContentRetriesTransient503AndSucceeds() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("AIzaTestKey", "gemini-3.5-flash-lite", builder.build(), new ObjectMapper());

        String responseJson = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"explanation\\":\\"Recovered\\"}"}]}}]}
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"High demand\"}}"));
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        String result = client.generateJsonContent("Explain fractions");
        assertEquals("{\"explanation\":\"Recovered\"}", result);
        server.verify();
    }
}
