package com.ilgarscode.edurank.dto.student;

public record StudentAnswerHistoryDto(
        Long questionId,
        String questionText,
        String selectedAnswer,
        String correctAnswer,
        boolean correct
) {
}
