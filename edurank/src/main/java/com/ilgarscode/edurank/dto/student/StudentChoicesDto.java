package com.ilgarscode.edurank.dto.student;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record StudentChoicesDto(

        @NotEmpty(message = "Ən azı bir ixtisas seçilməlidir")
        @Size(max = 20, message = "Ən çox 20 ixtisas seçmək olar")
        List<@NotBlank(message = "İxtisas adı boş ola bilməz") String> choices
) {
}
