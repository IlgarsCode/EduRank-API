package com.ilgarscode.edurank.dto.admission;

public record AdmissionSummaryDto(
        String message,
        int processedStudents,
        int placedStudents,
        int rejectedStudents
) {
}
