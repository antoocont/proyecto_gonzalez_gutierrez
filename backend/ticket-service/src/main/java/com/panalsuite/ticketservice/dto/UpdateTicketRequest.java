package com.panalsuite.ticketservice.dto;

import com.panalsuite.ticketservice.model.Priority;
import com.panalsuite.ticketservice.model.TicketCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateTicketRequest(
        @NotBlank(message = "El título es obligatorio")
        @Size(min = 5, max = 80, message = "El título debe tener entre 5 y 80 caracteres")
        @Pattern(regexp = ValidationPatterns.TEXT, message = "El título debe tener al menos 3 letras y solo letras, números y signos comunes")
        String title,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 500, message = "La descripción debe tener entre 10 y 500 caracteres")
        @Pattern(regexp = ValidationPatterns.TEXT, message = "La descripción debe tener al menos 3 letras y solo letras, números y signos comunes")
        String description,

        @NotBlank(message = "La sucursal es obligatoria")
        @Size(min = 3, max = 80, message = "La sucursal debe tener entre 3 y 80 caracteres")
        @Pattern(regexp = ValidationPatterns.BRANCH, message = "La sucursal debe tener al menos 3 letras y solo letras, números, espacios y . , # ° / -")
        String branch,

        @NotNull(message = "La categoría es obligatoria")
        TicketCategory category,

        @NotNull(message = "La prioridad es obligatoria")
        Priority priority,

        @NotNull(message = "El usuario que edita es obligatorio")
        @Positive(message = "El usuario que edita no es válido")
        Long actorId
) {
}