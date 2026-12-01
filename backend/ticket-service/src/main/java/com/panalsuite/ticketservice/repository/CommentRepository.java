package com.panalsuite.ticketservice.repository;

import com.panalsuite.ticketservice.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    Optional<Comment> findByIdAndTicketId(Long id, Long ticketId);
}