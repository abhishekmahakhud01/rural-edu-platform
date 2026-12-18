package com.ruraledu.dto;

import java.util.List;

public record AiPracticeQuizDto(
        Long sessionId,
        String subjectName,
        String topic,
        int grade,
        String language,
        String poweredBy,
        List<QuizQuestionDto> questions
) {
    public AiPracticeQuizDto(
            Long sessionId,
            String subjectName,
            String topic,
            int grade,
            String poweredBy,
            List<QuizQuestionDto> questions) {
        this(sessionId, subjectName, topic, grade, "en", poweredBy, questions);
    }
}
