package com.ilgarscode.edurank.dto.exam;

/** Result of a submitted exam. The score is a percentage (0-100). */
public record ExamSubmitResponseDto(
        Long sessionId,
        int score,
        int correctAnswers,
        int totalQuestions,
        boolean passed
) {
}
