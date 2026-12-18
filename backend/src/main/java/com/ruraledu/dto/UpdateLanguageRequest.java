package com.ruraledu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateLanguageRequest(
        @NotBlank(message = "Language code is required")
        @Pattern(regexp = "^(?i)(en|hi|mr|ta|te|bn|or)$", message = "Language must be en, hi, mr, ta, te, bn, or or")
        String preferredLanguage
) {
}
