package com.panalsuite.ticketservice.dto;

import com.panalsuite.ticketservice.model.Priority;
import com.panalsuite.ticketservice.model.Ticket;
import com.panalsuite.ticketservice.model.TicketCategory;
import com.panalsuite.ticketservice.model.TicketStatus;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketCategory category,
        Priority priority,
        TicketStatus status,
        String branch,
        Long requesterId,
        Long assigneeId,
        String team,
        Long createdAt,
        Long updatedAt
) {
    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getBranch(),
                ticket.getRequesterId(),
                ticket.getAssigneeId(),
                ticket.getTeam(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}