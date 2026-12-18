package com.ruraledu.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TutorRequest(
        @Size(max = 120, message = "Topic must be at most 120 characters")
        String topic,

        @Size(max = 500, message = "Question must be at most 500 characters")
        String question,

        @Pattern(regexp = "^(?i)(en|hi|mr|ta|te|bn|or)$", message = "Unsupported language code")
        String language
) {
    public TutorRequest(String topic, String question) {
        this(topic, question, null);
    }
}
