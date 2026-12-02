package com.ilgarscode.edurank.dto.exam;

public record ExamAnswerDto(
        Long questionId,
        String selectedAnswer
) {
}
