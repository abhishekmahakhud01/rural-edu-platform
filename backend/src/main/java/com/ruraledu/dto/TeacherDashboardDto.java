package com.ruraledu.dto;

import java.util.List;

public record TeacherDashboardDto(
        Integer gradeFilter,
        long totalStudents,
        long totalLessons,
        long totalQuestions,
        long totalQuizAttempts,
        int classAverageAccuracy,
        List<TeacherStudentProgressDto> students,
        List<TeacherWeakTopicDto> classTopics
) {
    public record TeacherStudentProgressDto(
            Long id,
            String fullName,
            String email,
            Integer grade,
            int totalPoints,
            int currentStreak,
            long quizzesCompleted,
            int accuracyPercent,
            int weakTopicCount,
            String topWeakTopic
    ) {
    }

    public record TeacherWeakTopicDto(
            String subjectName,
            String topic,
            Long lessonId,
            String lessonTitle,
            int totalAnswers,
            int correctAnswers,
            int accuracyPercent,
            String status
    ) {
    }
}
