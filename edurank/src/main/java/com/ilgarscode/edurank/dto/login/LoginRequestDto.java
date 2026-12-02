package com.ilgarscode.edurank.dto.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequestDto(

        @NotBlank(message = "Email boş ola bilməz")
        @Email(message = "Email formatı yanlışdır")
        String email,

        @NotBlank(message = "Şifrə boş ola bilməz")
        String password
) {
}
