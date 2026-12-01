package com.panalsuite.ticketservice.service;

import com.panalsuite.ticketservice.dto.AssignRequest;
import com.panalsuite.ticketservice.dto.CommentRequest;
import com.panalsuite.ticketservice.dto.CommentResponse;
import com.panalsuite.ticketservice.dto.CreateTicketRequest;
import com.panalsuite.ticketservice.dto.HistoryResponse;
import com.panalsuite.ticketservice.dto.StatusChangeRequest;
import com.panalsuite.ticketservice.dto.TicketResponse;
import com.panalsuite.ticketservice.dto.UpdateTicketRequest;
import com.panalsuite.ticketservice.exception.BusinessRuleException;
import com.panalsuite.ticketservice.exception.ResourceNotFoundException;
import com.panalsuite.ticketservice.model.Comment;
import com.panalsuite.ticketservice.model.Ticket;
import com.panalsuite.ticketservice.model.TicketHistory;
import com.panalsuite.ticketservice.model.TicketStatus;
import com.panalsuite.ticketservice.repository.CommentRepository;
import com.panalsuite.ticketservice.repository.TicketHistoryRepository;
import com.panalsuite.ticketservice.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final TicketHistoryRepository historyRepository;
    private final Clock clock;

    public TicketService(TicketRepository ticketRepository,
                         CommentRepository commentRepository,
                         TicketHistoryRepository historyRepository,
                         Clock clock) {
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.historyRepository = historyRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> findAll(Long requesterId, String team) {
        List<Ticket> tickets;
        if (requesterId != null) {
            tickets = ticketRepository.findByRequesterIdOrderByUpdatedAtDesc(requesterId);
        } else if (team != null && !team.isBlank()) {
            tickets = ticketRepository.findByTeamOrderByUpdatedAtDesc(team.trim());
        } else {
            tickets = ticketRepository.findAllByOrderByUpdatedAtDesc();
        }
        return tickets.stream().map(TicketResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse findById(Long id) {
        return TicketResponse.from(getTicket(id));
    }

    @Transactional
    public TicketResponse create(CreateTicketRequest request) {
        long now = clock.millis();
        Ticket ticket = new Ticket(
                request.title().trim(),
                request.description().trim(),
                request.category(),
                request.priority(),
                request.branch().trim(),
                request.requesterId(),
                now
        );
        ticket.addHistory(new TicketHistory(request.requesterId(), "Ticket creado", now));
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional
    public TicketResponse update(Long id, UpdateTicketRequest request) {
        Ticket ticket = getTicket(id);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("No se puede editar un ticket cerrado");
        }
        long now = clock.millis();
        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description().trim());
        ticket.setBranch(request.branch().trim());
        ticket.setCategory(request.category());
        ticket.setPriority(request.priority());
        ticket.setUpdatedAt(now);
        ticket.addHistory(new TicketHistory(request.actorId(), "Ticket editado", now));
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional
    public void delete(Long id) {
        Ticket ticket = getTicket(id);
        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new BusinessRuleException("Solo se pueden eliminar tickets en estado Abierto");
        }
        ticketRepository.delete(ticket);
    }

    @Transactional
    public TicketResponse changeStatus(Long id, StatusChangeRequest request) {
        Ticket ticket = getTicket(id);
        TicketStatus current = ticket.getStatus();
        TicketStatus target = request.status();
        if (!current.canMoveTo(target)) {
            throw new BusinessRuleException(
                    "No se puede cambiar de " + current.getLabel() + " a " + target.getLabel());
        }
        long now = clock.millis();
        ticket.setStatus(target);
        ticket.setUpdatedAt(now);
        ticket.addHistory(new TicketHistory(
                request.actorId(),
                "Estado cambiado de " + current.getLabel() + " a " + target.getLabel(),
                now
        ));
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional
    public TicketResponse assign(Long id, AssignRequest request) {
        Ticket ticket = getTicket(id);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("No se puede asignar un ticket cerrado");
        }
        long now = clock.millis();
        TicketStatus previous = ticket.getStatus();
        ticket.setAssigneeId(request.assigneeId());
        ticket.setUpdatedAt(now);
        ticket.addHistory(new TicketHistory(request.assigneeId(), "Responsable asignado", now));
        if (previous == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
            ticket.addHistory(new TicketHistory(
                    request.assigneeId(),
                    "Estado cambiado de " + previous.getLabel() + " a " + TicketStatus.IN_PROGRESS.getLabel(),
                    now + 1
            ));
        }
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> findComments(Long ticketId) {
        getTicket(ticketId);
        return commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .map(CommentResponse::from)
                .toList();
    }

    @Transactional
    public CommentResponse addComment(Long ticketId, CommentRequest request) {
        Ticket ticket = getTicket(ticketId);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("No se puede comentar un ticket cerrado");
        }
        long now = clock.millis();
        Comment comment = new Comment(request.authorId(), request.message().trim(), now);
        ticket.addComment(comment);
        ticket.setUpdatedAt(now);
        Comment saved = commentRepository.save(comment);
        return CommentResponse.from(saved);
    }

    @Transactional
    public void deleteComment(Long ticketId, Long commentId) {
        Ticket ticket = getTicket(ticketId);
        Comment comment = commentRepository.findByIdAndTicketId(commentId, ticketId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el comentario " + commentId + " en el ticket " + ticketId));
        ticket.getComments().remove(comment);
        ticket.setUpdatedAt(clock.millis());
    }

    @Transactional(readOnly = true)
    public List<HistoryResponse> findHistory(Long ticketId) {
        getTicket(ticketId);
        return historyRepository.findByTicketIdOrderByCreatedAtDesc(ticketId).stream()
                .map(HistoryResponse::from)
                .toList();
    }

    private Ticket getTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el ticket con id " + id));
    }
}