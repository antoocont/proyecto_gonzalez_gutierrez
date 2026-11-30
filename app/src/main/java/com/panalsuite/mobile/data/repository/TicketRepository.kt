package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.local.dao.CommentDao
import com.panalsuite.mobile.data.local.dao.HistoryDao
import com.panalsuite.mobile.data.local.dao.TicketDao
import com.panalsuite.mobile.data.local.dao.UserDao
import com.panalsuite.mobile.data.local.entity.CommentEntity
import com.panalsuite.mobile.data.local.entity.TicketEntity
import com.panalsuite.mobile.data.local.entity.TicketHistoryEntity
import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.data.remote.apiCall
import com.panalsuite.mobile.data.remote.ticket.AssignBody
import com.panalsuite.mobile.data.remote.ticket.CommentBody
import com.panalsuite.mobile.data.remote.ticket.CreateTicketBody
import com.panalsuite.mobile.data.remote.ticket.StatusChangeBody
import com.panalsuite.mobile.data.remote.ticket.TicketApi
import com.panalsuite.mobile.data.remote.ticket.TicketDto
import com.panalsuite.mobile.data.remote.ticket.UpdateTicketBody
import com.panalsuite.mobile.data.remote.ticket.toEntity
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.domain.model.TicketStatus
import kotlinx.coroutines.flow.Flow

typealias TransactionRunner = suspend (suspend () -> Unit) -> Unit

class TicketRepository(
    private val ticketDao: TicketDao,
    private val commentDao: CommentDao,
    private val historyDao: HistoryDao,
    private val userDao: UserDao,
    private val ticketApi: TicketApi,
    private val runInTransaction: TransactionRunner
) {

    fun observeTicketsFor(user: UserEntity): Flow<List<TicketEntity>> = when (user.role) {
        Role.REQUESTER -> ticketDao.observeByRequester(user.id)
        Role.RESOLVER -> ticketDao.observeByTeam(user.team)
        Role.SUPERVISOR -> ticketDao.observeAll()
    }

    fun observeTicket(ticketId: Long): Flow<TicketEntity?> = ticketDao.observeById(ticketId)

    fun observeComments(ticketId: Long): Flow<List<CommentEntity>> =
        commentDao.observeByTicket(ticketId)

    fun observeHistory(ticketId: Long): Flow<List<TicketHistoryEntity>> =
        historyDao.observeByTicket(ticketId)

    fun observeUsers(): Flow<List<UserEntity>> = userDao.observeAll()

    suspend fun refreshTicketsFor(user: UserEntity): Result<Unit> = apiCall {
        val remote = when (user.role) {
            Role.REQUESTER -> ticketApi.getTickets(requesterId = user.id)
            Role.RESOLVER -> ticketApi.getTickets(team = user.team)
            Role.SUPERVISOR -> ticketApi.getTickets()
        }
        val keepIds = remote.map { it.id }
        runInTransaction {
            when (user.role) {
                Role.REQUESTER -> ticketDao.deleteByRequesterExcept(user.id, keepIds)
                Role.RESOLVER -> ticketDao.deleteByTeamExcept(user.team, keepIds)
                Role.SUPERVISOR -> ticketDao.deleteAllExcept(keepIds)
            }
            ticketDao.upsertAll(remote.map { it.toEntity() })
        }
    }

    suspend fun refreshTicketDetail(ticketId: Long): Result<Unit> = apiCall {
        val ticket = ticketApi.getTicket(ticketId)
        val comments = ticketApi.getComments(ticketId)
        val history = ticketApi.getHistory(ticketId)
        runInTransaction {
            ticketDao.upsert(ticket.toEntity())
            commentDao.deleteByTicket(ticketId)
            commentDao.upsertAll(comments.map { it.toEntity() })
            historyDao.deleteByTicket(ticketId)
            historyDao.upsertAll(history.map { it.toEntity() })
        }
    }

    suspend fun createTicket(requester: UserEntity, draft: NewTicket): Result<Long> = apiCall {
        val created = ticketApi.createTicket(
            CreateTicketBody(
                title = draft.title.trim(),
                description = draft.description.trim(),
                branch = draft.branch.trim(),
                category = draft.category,
                priority = draft.priority,
                requesterId = requester.id
            )
        )
        ticketDao.upsert(created.toEntity())
        created.id
    }

    suspend fun changeStatus(
        ticketId: Long,
        newStatus: TicketStatus,
        actor: UserEntity
    ): Result<Unit> = apiCall {
        val updated = ticketApi.changeStatus(ticketId, StatusChangeBody(newStatus, actor.id))
        saveTicketWithHistory(updated)
    }

    suspend fun assignToMe(ticketId: Long, actor: UserEntity): Result<Unit> = apiCall {
        val updated = ticketApi.assign(ticketId, AssignBody(actor.id))
        saveTicketWithHistory(updated)
    }

    suspend fun addComment(ticketId: Long, author: UserEntity, message: String): Result<Unit> =
        apiCall {
            val comment = ticketApi.addComment(ticketId, CommentBody(author.id, message.trim()))
            val ticket = ticketApi.getTicket(ticketId)
            runInTransaction {
                ticketDao.upsert(ticket.toEntity())
                commentDao.upsert(comment.toEntity())
            }
        }

    suspend fun findTicket(ticketId: Long): TicketEntity? = ticketDao.findById(ticketId)

    suspend fun updateTicket(ticketId: Long, actor: UserEntity, draft: NewTicket): Result<Unit> =
        apiCall {
            val updated = ticketApi.updateTicket(
                ticketId,
                UpdateTicketBody(
                    title = draft.title.trim(),
                    description = draft.description.trim(),
                    branch = draft.branch.trim(),
                    category = draft.category,
                    priority = draft.priority,
                    actorId = actor.id
                )
            )
            saveTicketWithHistory(updated)
        }

    suspend fun deleteTicket(ticketId: Long): Result<Unit> = apiCall {
        ticketApi.deleteTicket(ticketId)
        ticketDao.deleteById(ticketId)
    }

    suspend fun deleteComment(ticketId: Long, commentId: Long): Result<Unit> = apiCall {
        ticketApi.deleteComment(ticketId, commentId)
        commentDao.deleteById(commentId)
    }

    private suspend fun saveTicketWithHistory(ticket: TicketDto) {
        val history = ticketApi.getHistory(ticket.id)
        runInTransaction {
            ticketDao.upsert(ticket.toEntity())
            historyDao.deleteByTicket(ticket.id)
            historyDao.upsertAll(history.map { it.toEntity() })
        }
    }
}