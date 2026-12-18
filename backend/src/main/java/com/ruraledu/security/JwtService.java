package com.ruraledu.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.entity.Student;
import com.ruraledu.util.UserRoles;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Generates and verifies stateless HS256 JWT tokens so students stay signed in
 * across requests without server-side session storage.
 */
@Service
public class JwtService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final byte[] secretBytes;
    private final long expirationMs;
    private final ObjectMapper objectMapper;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:604800000}") long expirationMs,
            ObjectMapper objectMapper) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMs = expirationMs;
        this.objectMapper = objectMapper;
    }

    public String generateToken(Student student) {
        long nowSeconds = Instant.now().getEpochSecond();
        long expSeconds = nowSeconds + Math.max(1L, expirationMs / 1000L);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", String.valueOf(student.getId()));
        payload.put("email", student.getEmail());
        payload.put("grade", student.getGrade());
        payload.put("role", UserRoles.normalize(student.getRole()));
        payload.put("iat", nowSeconds);
        payload.put("exp", expSeconds);

        try {
            String encodedHeader = URL_ENCODER.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
            String encodedPayload = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = sign(signingInput);
            return signingInput + "." + signature;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate authentication token", ex);
        }
    }

    public Optional<StudentPrincipal> parseToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }

        try {
            String signingInput = parts[0] + "." + parts[1];
            String expectedSignature = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }

            byte[] payloadBytes = URL_DECODER.decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<>() {});
            Object expObj = claims.get("exp");
            Object subObj = claims.get("sub");
            if (expObj == null || subObj == null) {
                return Optional.empty();
            }

            long expSeconds = ((Number) expObj).longValue();
            if (Instant.now().getEpochSecond() >= expSeconds) {
                return Optional.empty();
            }

            Long studentId = Long.parseLong(String.valueOf(subObj));
            String email = claims.get("email") != null ? String.valueOf(claims.get("email")) : "";
            Integer grade = claims.get("grade") instanceof Number num ? num.intValue() : null;
            String role = UserRoles.normalize(claims.get("role") != null ? String.valueOf(claims.get("role")) : null);
            return Optional.of(new StudentPrincipal(studentId, email, grade, role));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private String sign(String signingInput) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
        byte[] rawSignature = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        return URL_ENCODER.encodeToString(rawSignature);
    }
}
