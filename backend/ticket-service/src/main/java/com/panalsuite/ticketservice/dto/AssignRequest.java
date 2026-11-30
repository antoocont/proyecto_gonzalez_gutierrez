package com.panalsuite.ticketservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignRequest(
        @NotNull(message = "El responsable es obligatorio")
        @Positive(message = "El responsable no es válido")
        Long assigneeId
) {
}