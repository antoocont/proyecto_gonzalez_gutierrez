package com.panalsuite.ticketservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotNull(message = "El autor es obligatorio")
        @Positive(message = "El autor no es válido")
        Long authorId,

        @NotBlank(message = "El comentario es obligatorio")
        @Size(max = 300, message = "El comentario no puede superar 300 caracteres")
        String message
) {
}