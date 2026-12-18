package com.ruraledu.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateLessonRequest(
        @NotNull(message = "Subject is required")
        Long subjectId,

        @NotNull(message = "Class (grade) is required")
        @Min(value = 5, message = "Class must be between 5 and 10")
        @Max(value = 10, message = "Class must be between 5 and 10")
        Integer grade,

        @NotBlank(message = "Lesson title is required")
        @Size(max = 180, message = "Lesson title must be at most 180 characters")
        String title,

        @NotBlank(message = "Topic is required")
        @Size(max = 120, message = "Topic must be at most 120 characters")
        String topic,

        @Size(max = 500, message = "Summary must be at most 500 characters")
        String summary,

        @NotBlank(message = "Lesson content is required")
        String content,

        @Valid
        List<CreateQuestionRequest> questions
) {
}
