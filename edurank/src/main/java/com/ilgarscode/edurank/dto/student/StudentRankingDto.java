package com.ilgarscode.edurank.dto.student;

public record StudentRankingDto(
        Integer rank,
        String studentId,
        String fullName,
        Integer score
) {
}
