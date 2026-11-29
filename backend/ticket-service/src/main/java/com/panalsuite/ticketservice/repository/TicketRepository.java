package com.panalsuite.ticketservice.repository;

import com.panalsuite.ticketservice.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findAllByOrderByUpdatedAtDesc();

    List<Ticket> findByRequesterIdOrderByUpdatedAtDesc(Long requesterId);

    List<Ticket> findByTeamOrderByUpdatedAtDesc(String team);
}