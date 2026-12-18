package com.ruraledu.dto;

import java.time.Instant;
import java.util.List;

public record DashboardResponse(
        StudentDto student,
        int totalLessonsInGrade,
        int completedLessonsCount,
        int completionPercent,
        int quizzesTaken,
        int averageScorePercent,
        long badgesEarnedCount,
        List<SubjectProgressDto> subjectProgress,
        List<RecentAttemptDto> recentAttempts
) {
    public record SubjectProgressDto(
            Long subjectId,
            String subjectName,
            String icon,
            int totalLessons,
            int completedLessons
    ) {
    }

    public record RecentAttemptDto(
            Long attemptId,
            Long lessonId,
            String lessonTitle,
            String subjectName,
            String topic,
            int score,
            int totalQuestions,
            int pointsEarned,
            Instant completedAt
    ) {
    }
}
