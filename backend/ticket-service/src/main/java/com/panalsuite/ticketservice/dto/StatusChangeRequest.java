package com.panalsuite.ticketservice.dto;

import com.panalsuite.ticketservice.model.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StatusChangeRequest(
        @NotNull(message = "El nuevo estado es obligatorio")
        TicketStatus status,

        @NotNull(message = "El usuario que cambia el estado es obligatorio")
        @Positive(message = "El usuario que cambia el estado no es válido")
        Long actorId
) {
}