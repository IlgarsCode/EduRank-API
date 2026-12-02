package com.ilgarscode.edurank.dto.student;

public record StudentResultDto(
        String studentId,
        String fullName,
        Integer score,
        String admittedMajor,
        String status
) {
}
