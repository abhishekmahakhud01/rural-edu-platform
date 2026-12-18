package com.ruraledu.dto;

import java.time.Instant;
import java.util.List;

public record QuizResultDto(
        Long attemptId,
        Long lessonId,
        String lessonTitle,
        String subjectName,
        String topic,
        int score,
        int totalQuestions,
        int scorePercent,
        int pointsEarned,
        int totalPoints,
        int currentStreak,
        int longestStreak,
        List<BadgeDto> newlyEarnedBadges,
        Instant completedAt,
        List<QuestionFeedbackDto> results
) {
    public record QuestionFeedbackDto(
            Long questionId,
            String questionText,
            String selectedOption,
            String correctOption,
            boolean correct,
            String explanation
    ) {
    }
}
