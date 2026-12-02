package com.ilgarscode.edurank.dto.exam;

import com.ilgarscode.edurank.entity.Question;

/** Question as shown to a student during the exam: no correct answer. */
public record QuestionResponseDto(
        Long id,
        String subject,
        String text,
        String optionA,
        String optionB,
        String optionC,
        String optionD
) {

    public static QuestionResponseDto from(Question question) {
        return new QuestionResponseDto(
                question.getId(),
                question.getSubject(),
                question.getText(),
                question.getOptionA(),
                question.getOptionB(),
                question.getOptionC(),
                question.getOptionD()
        );
    }
}
