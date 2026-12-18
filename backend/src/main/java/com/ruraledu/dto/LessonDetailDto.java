package com.ruraledu.dto;

import com.ruraledu.entity.Lesson;

public record LessonDetailDto(
        Long id,
        Long subjectId,
        String subjectName,
        Integer grade,
        String title,
        String topic,
        String summary,
        String content,
        Integer orderIndex,
        boolean completed
) {
    public static LessonDetailDto from(Lesson lesson, boolean completed) {
        return new LessonDetailDto(
                lesson.getId(),
                lesson.getSubject().getId(),
                lesson.getSubject().getName(),
                lesson.getGrade(),
                lesson.getTitle(),
                lesson.getTopic(),
                lesson.getSummary(),
                lesson.getContent(),
                lesson.getOrderIndex(),
                completed
        );
    }
}
