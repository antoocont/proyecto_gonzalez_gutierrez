package com.panalsuite.userservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Pattern(regexp = ValidationPatterns.EMAIL, message = "El correo debe tener el formato usuario@dominio.cl")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        String password
) {
}