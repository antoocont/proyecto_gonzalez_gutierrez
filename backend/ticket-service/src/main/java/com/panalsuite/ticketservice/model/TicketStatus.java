package com.panalsuite.ticketservice.model;

import java.util.List;

public enum TicketStatus {
    OPEN("Abierto"),
    IN_PROGRESS("En curso"),
    ON_HOLD("En espera"),
    RESOLVED("Resuelto"),
    CLOSED("Cerrado");

    private final String label;

    TicketStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public List<TicketStatus> nextStatuses() {
        return switch (this) {
            case OPEN -> List.of(IN_PROGRESS);
            case IN_PROGRESS -> List.of(ON_HOLD, RESOLVED);
            case ON_HOLD -> List.of(IN_PROGRESS);
            case RESOLVED -> List.of(CLOSED, IN_PROGRESS);
            case CLOSED -> List.of();
        };
    }

    public boolean canMoveTo(TicketStatus target) {
        return nextStatuses().contains(target);
    }
}