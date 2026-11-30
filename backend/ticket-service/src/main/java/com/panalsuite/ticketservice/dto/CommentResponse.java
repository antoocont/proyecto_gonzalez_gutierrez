package com.panalsuite.ticketservice.dto;

import com.panalsuite.ticketservice.model.Comment;

public record CommentResponse(
        Long id,
        Long ticketId,
        Long authorId,
        String message,
        Long createdAt
) {
    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getAuthorId(),
                comment.getMessage(),
                comment.getCreatedAt()
        );
    }
}