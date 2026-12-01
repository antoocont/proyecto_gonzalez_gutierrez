package com.panalsuite.mobile.testutil

import com.panalsuite.mobile.data.local.entity.CommentEntity
import com.panalsuite.mobile.data.local.entity.TicketEntity
import com.panalsuite.mobile.data.local.entity.TicketHistoryEntity
import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.data.remote.ticket.CommentDto
import com.panalsuite.mobile.data.remote.ticket.HistoryDto
import com.panalsuite.mobile.data.remote.ticket.TicketDto
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.domain.model.TicketStatus
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response


object TestData {

    val camila = UserEntity(1, "Camila Rojas", "camila.rojas@panalsuite.test", "hash", Role.REQUESTER, "Tiendas")
    val javiera = UserEntity(2, "Javiera Mora", "javiera.mora@panalsuite.test", "hash", Role.REQUESTER, "Farmacia")
    val diego = UserEntity(3, "Diego Fuentes", "diego.fuentes@panalsuite.test", "hash", Role.RESOLVER, "Soporte TI")
    val valentina = UserEntity(4, "Valentina Soto", "valentina.soto@panalsuite.test", "hash", Role.RESOLVER, "Infraestructura")
    val matias = UserEntity(5, "Matías Pizarro", "matias.pizarro@panalsuite.test", "hash", Role.SUPERVISOR, "Operaciones")
    val users = listOf(camila, javiera, diego, valentina, matias)

    fun ticket(
        id: Long = 1,
        status: TicketStatus = TicketStatus.OPEN,
        priority: Priority = Priority.MEDIUM,
        requesterId: Long = camila.id,
        assigneeId: Long? = null,
        team: String = "Soporte TI"
    ) = TicketEntity(
        id = id,
        title = "Ticket $id",
        description = "Descripción del ticket $id",
        category = TicketCategory.STORE,
        priority = priority,
        status = status,
        branch = "Tienda Maipú",
        requesterId = requesterId,
        assigneeId = assigneeId,
        team = team,
        createdAt = 1_000L,
        updatedAt = 2_000L
    )

    fun ticketDto(
        id: Long = 1,
        status: TicketStatus = TicketStatus.OPEN,
        requesterId: Long = camila.id,
        assigneeId: Long? = null
    ) = TicketDto(
        id = id,
        title = "Ticket $id",
        description = "Descripción del ticket $id",
        category = TicketCategory.STORE,
        priority = Priority.MEDIUM,
        status = status,
        branch = "Tienda Maipú",
        requesterId = requesterId,
        assigneeId = assigneeId,
        team = "Soporte TI",
        createdAt = 1_000L,
        updatedAt = 2_000L
    )

    fun comment(id: Long, ticketId: Long, authorId: Long) =
        CommentEntity(id = id, ticketId = ticketId, authorId = authorId, message = "Comentario $id", createdAt = 3_000L)

    fun history(id: Long, ticketId: Long, authorId: Long) =
        TicketHistoryEntity(id = id, ticketId = ticketId, authorId = authorId, description = "Cambio $id", createdAt = 4_000L)

    fun commentDto(id: Long, ticketId: Long, authorId: Long) =
        CommentDto(id = id, ticketId = ticketId, authorId = authorId, message = "Comentario $id", createdAt = 3_000L)

    fun historyDto(id: Long, ticketId: Long, authorId: Long) =
        HistoryDto(id = id, ticketId = ticketId, authorId = authorId, description = "Cambio $id", createdAt = 4_000L)


    fun httpError(code: Int, body: String): HttpException =
        HttpException(Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())))
}