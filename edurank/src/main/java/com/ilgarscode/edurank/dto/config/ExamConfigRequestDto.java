package com.ilgarscode.edurank.dto.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ExamConfigRequestDto(

        @NotNull(message = "Sual sayı göstərilməlidir")
        @Min(value = 1, message = "Ən azı 1 sual olmalıdır")
        @Max(value = 200, message = "Ən çox 200 sual ola bilər")
        Integer questionCount,

        @NotNull(message = "Müddət göstərilməlidir")
        @Min(value = 1, message = "Müddət ən azı 1 dəqiqə olmalıdır")
        @Max(value = 600, message = "Müddət ən çox 600 dəqiqə ola bilər")
        Integer durationMinutes,

        @NotNull(message = "Keçid balı göstərilməlidir")
        @Min(value = 0, message = "Keçid balı 0-100 arasında olmalıdır")
        @Max(value = 100, message = "Keçid balı 0-100 arasında olmalıdır")
        Integer passingScore
) {
}
