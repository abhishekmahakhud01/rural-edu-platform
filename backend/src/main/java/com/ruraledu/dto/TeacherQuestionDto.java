package com.ruraledu.dto;

import com.ruraledu.entity.Question;

public record TeacherQuestionDto(
        Long id,
        Long lessonId,
        String lessonTitle,
        String topic,
        String questionText,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String correctOption,
        String explanation,
        String difficulty
) {
    public static TeacherQuestionDto from(Question question) {
        return new TeacherQuestionDto(
                question.getId(),
                question.getLesson().getId(),
                question.getLesson().getTitle(),
                question.getTopic(),
                question.getQuestionText(),
                question.getOptionA(),
                question.getOptionB(),
                question.getOptionC(),
                question.getOptionD(),
                question.getCorrectOption(),
                question.getExplanation(),
                question.getDifficulty()
        );
    }
}
