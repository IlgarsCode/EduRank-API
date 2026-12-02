package com.ilgarscode.edurank.dto.exam;

import com.ilgarscode.edurank.entity.ExamStatus;

import java.time.LocalDateTime;
import java.util.List;

public record ExamWindowDto(
        Long sessionId,
        ExamStatus status,
        LocalDateTime startedAt,
        LocalDateTime endsAt,
        long remainingSeconds,
        int totalQuestions,
        List<QuestionResponseDto> questions
) {
}
