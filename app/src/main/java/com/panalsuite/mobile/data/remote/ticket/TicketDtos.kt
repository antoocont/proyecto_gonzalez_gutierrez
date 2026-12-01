package com.panalsuite.mobile.data.remote.ticket

import com.panalsuite.mobile.data.local.entity.CommentEntity
import com.panalsuite.mobile.data.local.entity.TicketEntity
import com.panalsuite.mobile.data.local.entity.TicketHistoryEntity
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.domain.model.TicketStatus

data class TicketDto(
    val id: Long,
    val title: String,
    val description: String,
    val category: TicketCategory,
    val priority: Priority,
    val status: TicketStatus,
    val branch: String,
    val requesterId: Long,
    val assigneeId: Long?,
    val team: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class CommentDto(
    val id: Long,
    val ticketId: Long,
    val authorId: Long,
    val message: String,
    val createdAt: Long
)

data class HistoryDto(
    val id: Long,
    val ticketId: Long,
    val authorId: Long,
    val description: String,
    val createdAt: Long
)

data class CreateTicketBody(
    val title: String,
    val description: String,
    val branch: String,
    val category: TicketCategory,
    val priority: Priority,
    val requesterId: Long
)

data class UpdateTicketBody(
    val title: String,
    val description: String,
    val branch: String,
    val category: TicketCategory,
    val priority: Priority,
    val actorId: Long
)

data class StatusChangeBody(
    val status: TicketStatus,
    val actorId: Long
)

data class AssignBody(
    val assigneeId: Long
)

data class CommentBody(
    val authorId: Long,
    val message: String
)

fun TicketDto.toEntity() = TicketEntity(
    id = id,
    title = title,
    description = description,
    category = category,
    priority = priority,
    status = status,
    branch = branch,
    requesterId = requesterId,
    assigneeId = assigneeId,
    team = team,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CommentDto.toEntity() = CommentEntity(
    id = id,
    ticketId = ticketId,
    authorId = authorId,
    message = message,
    createdAt = createdAt
)

fun HistoryDto.toEntity() = TicketHistoryEntity(
    id = id,
    ticketId = ticketId,
    authorId = authorId,
    description = description,
    createdAt = createdAt
)