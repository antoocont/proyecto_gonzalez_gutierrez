package com.panalsuite.ticketservice.model;

public enum TicketCategory {
    STORE,
    PHARMACY,
    SUPPLIER,
    INFRASTRUCTURE,
    INTERNAL_SUPPORT;

    public static final String TEAM_SUPPORT = "Soporte TI";
    public static final String TEAM_INFRASTRUCTURE = "Infraestructura";

    public String responsibleTeam() {
        return switch (this) {
            case INFRASTRUCTURE, PHARMACY -> TEAM_INFRASTRUCTURE;
            case STORE, SUPPLIER, INTERNAL_SUPPORT -> TEAM_SUPPORT;
        };
    }
}