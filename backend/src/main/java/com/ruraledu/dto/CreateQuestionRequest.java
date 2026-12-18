package com.ruraledu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateQuestionRequest(
        @Size(max = 120, message = "Topic must be at most 120 characters")
        String topic,

        @NotBlank(message = "Question text is required")
        @Size(max = 2000, message = "Question text must be at most 2000 characters")
        String questionText,

        @NotBlank(message = "Option A is required")
        @Size(max = 255, message = "Option A must be at most 255 characters")
        String optionA,

        @NotBlank(message = "Option B is required")
        @Size(max = 255, message = "Option B must be at most 255 characters")
        String optionB,

        @NotBlank(message = "Option C is required")
        @Size(max = 255, message = "Option C must be at most 255 characters")
        String optionC,

        @NotBlank(message = "Option D is required")
        @Size(max = 255, message = "Option D must be at most 255 characters")
        String optionD,

        @NotBlank(message = "Correct option is required")
        @Pattern(regexp = "^(?i)[A-D]$", message = "Correct option must be A, B, C, or D")
        String correctOption,

        @Size(max = 1000, message = "Explanation must be at most 1000 characters")
        String explanation,

        @Pattern(regexp = "^(?i)(EASY|MEDIUM|HARD)$", message = "Difficulty must be EASY, MEDIUM, or HARD")
        String difficulty
) {
}
