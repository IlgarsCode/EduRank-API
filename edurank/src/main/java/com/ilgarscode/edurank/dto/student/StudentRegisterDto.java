package com.ilgarscode.edurank.dto.student;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StudentRegisterDto(

        @NotBlank(message = "FIN boş ola bilməz")
        @Pattern(
                regexp = "^[A-Za-z0-9]{7}$",
                message = "FIN 7 simvoldan (hərf və rəqəm) ibarət olmalıdır"
        )
        String id,

        @NotBlank(message = "Ad boş ola bilməz")
        @Size(max = 50, message = "Ad ən çox 50 simvol ola bilər")
        String name,

        @NotBlank(message = "Soyad boş ola bilməz")
        @Size(max = 50, message = "Soyad ən çox 50 simvol ola bilər")
        String surname,

        @NotBlank(message = "Email boş ola bilməz")
        @Email(message = "Email formatı yanlışdır")
        @Size(max = 100, message = "Email ən çox 100 simvol ola bilər")
        String email,

        @NotBlank(message = "Şifrə boş ola bilməz")
        @Size(min = 8, max = 72, message = "Şifrə 8-72 simvol olmalıdır")
        String password
) {
}
