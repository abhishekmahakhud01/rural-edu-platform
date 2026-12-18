package com.ruraledu.dto;

import java.util.List;

public record QuizDto(
        Long lessonId,
        String lessonTitle,
        String subjectName,
        Integer grade,
        String topic,
        List<QuizQuestionDto> questions
) {
}
