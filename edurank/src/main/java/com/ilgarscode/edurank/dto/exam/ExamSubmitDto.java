package com.ilgarscode.edurank.dto.exam;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

/** Answers keyed by question id, e.g. {"answers": {"12": "A", "15": "C"}}. */
public record ExamSubmitDto(

        @NotNull(message = "Cavablar göndərilməlidir")
        Map<Long, @NotNull @Pattern(
                regexp = "^[A-Da-d]$",
                message = "Cavab A, B, C və ya D olmalıdır"
        ) String> answers
) {
}
