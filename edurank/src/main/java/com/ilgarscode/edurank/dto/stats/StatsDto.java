package com.ilgarscode.edurank.dto.stats;

public record StatsDto(
        long totalStudents,
        long examParticipants,
        long admittedStudents,
        double averageScore,
        int highestScore,
        int lowestScore
) {
}
