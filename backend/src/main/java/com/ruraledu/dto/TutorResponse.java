package com.ruraledu.dto;

import java.util.List;

public record TutorResponse(
        String focusTopic,
        String subjectName,
        String language,
        String poweredBy,
        String explanation,
        List<String> keySteps,
        List<String> commonMistakes,
        List<RecommendedLessonDto> recommendedLessons
) {
    public TutorResponse(
            String focusTopic,
            String subjectName,
            String poweredBy,
            String explanation,
            List<String> keySteps,
            List<String> commonMistakes,
            List<RecommendedLessonDto> recommendedLessons) {
        this(focusTopic, subjectName, "en", poweredBy, explanation, keySteps, commonMistakes, recommendedLessons);
    }

    public record RecommendedLessonDto(
            Long lessonId,
            String title,
            String subjectName,
            String topic,
            int grade,
            String reason
    ) {
    }
}
