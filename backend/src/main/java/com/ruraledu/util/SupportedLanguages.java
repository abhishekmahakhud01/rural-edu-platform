package com.ruraledu.util;

import java.util.Map;

/**
 * Maps supported language codes to human-readable names for AI prompts and validation.
 */
public final class SupportedLanguages {

    public static final String DEFAULT_CODE = "en";

    private static final Map<String, String> CODE_TO_LABEL = Map.of(
            "en", "English",
            "hi", "Hindi (हिन्दी)",
            "mr", "Marathi (मराठी)",
            "ta", "Tamil (தமிழ்)",
            "te", "Telugu (తెలుగు)",
            "bn", "Bengali (বাংলা)",
            "or", "Odia (ଓଡ଼ିଆ)"
    );

    private SupportedLanguages() {
    }

    public static String normalize(String code) {
        if (code == null || code.isBlank()) {
            return DEFAULT_CODE;
        }
        String trimmed = code.trim().toLowerCase();
        return CODE_TO_LABEL.containsKey(trimmed) ? trimmed : DEFAULT_CODE;
    }

    public static boolean isSupported(String code) {
        return code != null && CODE_TO_LABEL.containsKey(code.trim().toLowerCase());
    }

    public static String promptInstruction(String code) {
        String normalized = normalize(code);
        if (DEFAULT_CODE.equals(normalized)) {
            return "English";
        }
        return CODE_TO_LABEL.get(normalized) + " (keep technical math/science terms easy to understand)";
    }
}
