package com.ruraledu.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;

public record SubmitQuizRequest(
        @NotEmpty(message = "Please answer at least one question before submitting.")
        @Valid
        List<AnswerSubmission> answers
) {
    public record AnswerSubmission(
            @NotNull(message = "Question ID is required")
            Long questionId,

            @NotBlank(message = "Selected option is required")
            @Pattern(regexp = "^[A-Da-d]$", message = "Selected option must be A, B, C, or D")
            String selectedOption
    ) {
    }
}
