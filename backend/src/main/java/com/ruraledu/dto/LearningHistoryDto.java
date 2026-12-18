package com.ruraledu.dto;

import java.time.Instant;
import java.util.List;

public record LearningHistoryDto(
        int totalAttempts,
        int completedLessonsCount,
        int averageScorePercent,
        List<AttemptHistoryItemDto> attempts
) {
    public record AttemptHistoryItemDto(
            Long attemptId,
            Long lessonId,
            String lessonTitle,
            String subjectName,
            Integer grade,
            String topic,
            int score,
            int totalQuestions,
            int scorePercent,
            int pointsEarned,
            Instant completedAt
    ) {
    }
}
