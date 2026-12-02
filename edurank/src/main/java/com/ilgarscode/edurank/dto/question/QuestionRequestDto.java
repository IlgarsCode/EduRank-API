package com.ilgarscode.edurank.dto.question;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record QuestionRequestDto(

        @NotBlank(message = "Fənn boş ola bilməz")
        @Size(max = 100)
        String subject,

        @NotBlank(message = "Sualın mətni boş ola bilməz")
        @Size(max = 255)
        String text,

        @NotBlank(message = "A variantı boş ola bilməz") @Size(max = 255) String optionA,
        @NotBlank(message = "B variantı boş ola bilməz") @Size(max = 255) String optionB,
        @NotBlank(message = "C variantı boş ola bilməz") @Size(max = 255) String optionC,
        @NotBlank(message = "D variantı boş ola bilməz") @Size(max = 255) String optionD,

        @NotBlank(message = "Düzgün cavab göstərilməlidir")
        @Pattern(regexp = "^[A-Da-d]$", message = "Düzgün cavab A, B, C və ya D olmalıdır")
        String correctAnswer
) {
}
