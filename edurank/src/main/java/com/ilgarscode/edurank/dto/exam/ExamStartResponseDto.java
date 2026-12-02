package com.ilgarscode.edurank.dto.exam;

import java.time.LocalDateTime;
import java.util.List;

public record ExamStartResponseDto(
        Long sessionId,
        LocalDateTime startedAt,
        LocalDateTime endsAt,
        long remainingSeconds,
        List<QuestionResponseDto> questions
) {
}
