package com.ruraledu.dto;

import com.ruraledu.entity.Lesson;

public record TeacherLessonDto(
        Long id,
        Long subjectId,
        String subjectName,
        Integer grade,
        String title,
        String topic,
        String summary,
        Integer orderIndex,
        long questionCount
) {
    public static TeacherLessonDto from(Lesson lesson, long questionCount) {
        return new TeacherLessonDto(
                lesson.getId(),
                lesson.getSubject().getId(),
                lesson.getSubject().getName(),
                lesson.getGrade(),
                lesson.getTitle(),
                lesson.getTopic(),
                lesson.getSummary(),
                lesson.getOrderIndex(),
                questionCount
        );
    }
}
