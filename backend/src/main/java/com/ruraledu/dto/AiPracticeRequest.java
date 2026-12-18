package com.ruraledu.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AiPracticeRequest(
        @Size(max = 120, message = "Topic must be at most 120 characters")
        String topic,

        @Min(value = 1, message = "Question count must be between 1 and 20")
        @Max(value = 20, message = "Question count must be between 1 and 20")
        Integer questionCount,

        @Pattern(regexp = "^(?i)(MIXED|EASY|MEDIUM|HARD)$", message = "Difficulty must be MIXED, EASY, MEDIUM, or HARD")
        String difficulty,

        @Size(max = 300, message = "Custom focus must be at most 300 characters")
        String customFocus,

        @Pattern(regexp = "^(?i)(en|hi|mr|ta|te|bn|or)$", message = "Unsupported language code")
        String language
) {
    public AiPracticeRequest(String topic, Integer questionCount) {
        this(topic, questionCount, null, null, null);
    }

    public AiPracticeRequest(String topic, Integer questionCount, String difficulty, String customFocus) {
        this(topic, questionCount, difficulty, customFocus, null);
    }
}
