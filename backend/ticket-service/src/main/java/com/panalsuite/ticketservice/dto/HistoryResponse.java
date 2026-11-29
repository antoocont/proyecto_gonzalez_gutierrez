package com.panalsuite.ticketservice.dto;

import com.panalsuite.ticketservice.model.TicketHistory;

public record HistoryResponse(
        Long id,
        Long ticketId,
        Long authorId,
        String description,
        Long createdAt
) {
    public static HistoryResponse from(TicketHistory entry) {
        return new HistoryResponse(
                entry.getId(),
                entry.getTicket().getId(),
                entry.getAuthorId(),
                entry.getDescription(),
                entry.getCreatedAt()
        );
    }
}