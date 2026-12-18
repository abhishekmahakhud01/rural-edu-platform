package com.ruraledu.dto;

import com.ruraledu.entity.Lesson;

public record LessonSummaryDto(
        Long id,
        Long subjectId,
        String subjectName,
        Integer grade,
        String title,
        String topic,
        String summary,
        Integer orderIndex,
        boolean completed
) {
    public static LessonSummaryDto from(Lesson lesson, boolean completed) {
        return new LessonSummaryDto(
                lesson.getId(),
                lesson.getSubject().getId(),
                lesson.getSubject().getName(),
                lesson.getGrade(),
                lesson.getTitle(),
                lesson.getTopic(),
                lesson.getSummary(),
                lesson.getOrderIndex(),
                completed
        );
    }
}
