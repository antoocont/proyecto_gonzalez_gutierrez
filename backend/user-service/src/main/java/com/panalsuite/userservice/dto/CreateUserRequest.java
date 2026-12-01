package com.panalsuite.userservice.dto;

import com.panalsuite.userservice.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
        @Pattern(regexp = ValidationPatterns.NAME, message = "El nombre solo puede tener letras, espacios, guiones o apóstrofos")
        String fullName,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 120, message = "El correo no puede superar 120 caracteres")
        @Pattern(regexp = ValidationPatterns.EMAIL, message = "El correo debe tener el formato usuario@dominio.cl")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
        @Pattern(regexp = ValidationPatterns.PASSWORD, message = "La contraseña debe tener al menos una letra y un número, sin espacios")
        String password,

        @NotNull(message = "El rol es obligatorio")
        Role role,

        @NotBlank(message = "El equipo es obligatorio")
        @Size(max = 60, message = "El equipo no puede superar 60 caracteres")
        @Pattern(regexp = ValidationPatterns.TEAM, message = "El equipo solo puede tener letras, números, espacios o guiones")
        String team
) {
}