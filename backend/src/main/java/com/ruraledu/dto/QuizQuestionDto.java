package com.ruraledu.dto;

import com.ruraledu.entity.Question;

public record QuizQuestionDto(
        Long id,
        String topic,
        String questionText,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String difficulty
) {
    public static QuizQuestionDto from(Question question) {
        return new QuizQuestionDto(
                question.getId(),
                question.getTopic(),
                question.getQuestionText(),
                question.getOptionA(),
                question.getOptionB(),
                question.getOptionC(),
                question.getOptionD(),
                question.getDifficulty()
        );
    }
}
