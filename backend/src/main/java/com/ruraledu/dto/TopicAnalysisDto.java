package com.ruraledu.dto;

import java.util.List;

public record TopicAnalysisDto(
        int totalAnswersAnalyzed,
        int overallAccuracyPercent,
        int weakTopicsCount,
        int needsPracticeCount,
        int strongTopicsCount,
        List<TopicPerformanceDto> topics,
        List<TopicPerformanceDto> weakTopics,
        List<TopicPerformanceDto> strongTopics,
        List<MistakeSummaryDto> recentMistakes
) {
    public record TopicPerformanceDto(
            String topic,
            String subjectName,
            Long lessonId,
            String lessonTitle,
            int totalAnswered,
            int correctCount,
            int incorrectCount,
            int accuracyPercent,
            String status
    ) {
    }

    public record MistakeSummaryDto(
            Long questionId,
            String subjectName,
            String topic,
            Long lessonId,
            String lessonTitle,
            String questionText,
            String selectedOption,
            String correctOption,
            String explanation
    ) {
    }
}
