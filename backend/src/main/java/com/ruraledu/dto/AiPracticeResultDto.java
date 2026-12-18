package com.ruraledu.dto;

import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import java.time.Instant;
import java.util.List;

public record AiPracticeResultDto(
        Long sessionId,
        String subjectName,
        String topic,
        int score,
        int totalQuestions,
        int scorePercent,
        int pointsEarned,
        int totalPoints,
        Instant completedAt,
        List<QuestionFeedbackDto> results
) {
}
