package com.ilgarscode.edurank.dto.exam;

import com.ilgarscode.edurank.entity.ExamSession;
import com.ilgarscode.edurank.entity.ExamStatus;

import java.time.LocalDateTime;

public record ExamSessionDto(
        Long id,
        String studentId,
        String studentFullName,
        Integer score,
        ExamStatus status,
        LocalDateTime startedAt,
        LocalDateTime endsAt
) {

    public static ExamSessionDto from(ExamSession session) {
        return new ExamSessionDto(
                session.getId(),
                session.getStudent().getId(),
                session.getStudent().getFullName(),
                session.getScore(),
                session.getStatus(),
                session.getStartedAt(),
                session.getEndsAt()
        );
    }
}
