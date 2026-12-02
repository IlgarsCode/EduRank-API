package com.ilgarscode.edurank.dto.major;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MajorRequestDto(

        @NotBlank(message = "İxtisas adı boş ola bilməz")
        @Size(max = 150, message = "İxtisas adı ən çox 150 simvol ola bilər")
        String name,

        @NotNull(message = "Kvota göstərilməlidir")
        @Min(value = 0, message = "Kvota mənfi ola bilməz")
        @Max(value = 100000, message = "Kvota çox böyükdür")
        Integer quota
) {
}
