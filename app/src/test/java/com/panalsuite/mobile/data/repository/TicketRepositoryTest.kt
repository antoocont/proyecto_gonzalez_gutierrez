package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.local.dao.CommentDao
import com.panalsuite.mobile.data.local.dao.HistoryDao
import com.panalsuite.mobile.data.local.dao.TicketDao
import com.panalsuite.mobile.data.local.dao.UserDao
import com.panalsuite.mobile.data.remote.MESSAGE_NO_CONNECTION
import com.panalsuite.mobile.data.remote.MESSAGE_TIMEOUT
import com.panalsuite.mobile.data.remote.ticket.AssignBody
import com.panalsuite.mobile.data.remote.ticket.CommentBody
import com.panalsuite.mobile.data.remote.ticket.CreateTicketBody
import com.panalsuite.mobile.data.remote.ticket.StatusChangeBody
import com.panalsuite.mobile.data.remote.ticket.TicketApi
import com.panalsuite.mobile.data.remote.ticket.UpdateTicketBody
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Prueba TicketRepository sin base de datos ni red: los DAO de Room y TicketApi (Retrofit)
 * se reemplazan por mocks de MockK. Se verifica que el repositorio llame a la API correcta
 * y que solo guarde en Room cuando el servidor responde bien.
 */
class TicketRepositoryTest {

    private val ticketDao = mockk<TicketDao>(relaxed = true)
    private val commentDao = mockk<CommentDao>(relaxed = true)
    private val historyDao = mockk<HistoryDao>(relaxed = true)
    private val userDao = mockk<UserDao>(relaxed = true)
    private val api = mockk<TicketApi>()
    private var transactions = 0

    private lateinit var repository: TicketRepository

    @Before
    fun setUp() {
        repository = TicketRepository(
            ticketDao = ticketDao,
            commentDao = commentDao,
            historyDao = historyDao,
            userDao = userDao,
            ticketApi = api,
            runInTransaction = { block ->
                transactions++
                block()
            }
        )
    }

    @Test
    fun observeTicketsFor_usesTheQueryThatMatchesEachRole() {
        val requesterFlow = flowOf(listOf(TestData.ticket(1)))
        val teamFlow = flowOf(listOf(TestData.ticket(2)))
        val allFlow = flowOf(listOf(TestData.ticket(3)))
        every { ticketDao.observeByRequester(TestData.camila.id) } returns requesterFlow
        every { ticketDao.observeByTeam(TestData.diego.team) } returns teamFlow
        every { ticketDao.observeAll() } returns allFlow

        assertSame(requesterFlow, repository.observeTicketsFor(TestData.camila))
        assertSame(teamFlow, repository.observeTicketsFor(TestData.diego))
        assertSame(allFlow, repository.observeTicketsFor(TestData.matias))
    }

    @Test
    fun observeDetailFlows_delegateToRoom() {
        val ticketFlow = flowOf(TestData.ticket(1))
        val commentsFlow = flowOf(listOf(TestData.comment(1, 1, 1)))
        val historyFlow = flowOf(listOf(TestData.history(1, 1, 1)))
        val usersFlow = flowOf(TestData.users)
        every { ticketDao.observeById(1) } returns ticketFlow
        every { commentDao.observeByTicket(1) } returns commentsFlow
        every { historyDao.observeByTicket(1) } returns historyFlow
        every { userDao.observeAll() } returns usersFlow

        assertSame(ticketFlow, repository.observeTicket(1))
        assertSame(commentsFlow, repository.observeComments(1))
        assertSame(historyFlow, repository.observeHistory(1))
        assertSame(usersFlow, repository.observeUsers())
    }

    @Test
    fun refreshTicketsFor_requester_keepsOnlyServerTicketsOfThatRequester() = runTest {
        coEvery { api.getTickets(TestData.camila.id, null) } returns
                listOf(TestData.ticketDto(1), TestData.ticketDto(6))

        val result = repository.refreshTicketsFor(TestData.camila)

        assertTrue(result.isSuccess)
        coVerify { ticketDao.deleteByRequesterExcept(TestData.camila.id, listOf(1L, 6L)) }
        coVerify { ticketDao.upsertAll(listOf(TestData.ticket(1), TestData.ticket(6))) }
        assertEquals(1, transactions)
    }

    @Test
    fun refreshTicketsFor_resolver_filtersByTeam() = runTest {
        coEvery { api.getTickets(null, TestData.diego.team) } returns listOf(TestData.ticketDto(3))

        repository.refreshTicketsFor(TestData.diego)

        coVerify { ticketDao.deleteByTeamExcept(TestData.diego.team, listOf(3L)) }
    }

    @Test
    fun refreshTicketsFor_supervisor_replacesAllTickets() = runTest {
        coEvery { api.getTickets(null, null) } returns listOf(TestData.ticketDto(1), TestData.ticketDto(2))

        repository.refreshTicketsFor(TestData.matias)

        coVerify { ticketDao.deleteAllExcept(listOf(1L, 2L)) }
    }

    @Test
    fun refreshTicketsFor_withoutConnection_returnsFriendlyErrorAndDoesNotTouchRoom() = runTest {
        coEvery { api.getTickets(any(), any()) } throws IOException("sin red")

        val result = repository.refreshTicketsFor(TestData.camila)

        assertEquals(MESSAGE_NO_CONNECTION, result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { ticketDao.upsertAll(any()) }
    }

    @Test
    fun refreshTicketsFor_timeout_returnsTimeoutMessage() = runTest {
        coEvery { api.getTickets(any(), any()) } throws SocketTimeoutException()

        val result = repository.refreshTicketsFor(TestData.camila)

        assertEquals(MESSAGE_TIMEOUT, result.exceptionOrNull()?.message)
    }

    @Test
    fun refreshTicketDetail_replacesCommentsAndHistoryOfTheTicket() = runTest {
        coEvery { api.getTicket(1) } returns TestData.ticketDto(1)
        coEvery { api.getComments(1) } returns listOf(TestData.commentDto(10, 1, 3))
        coEvery { api.getHistory(1) } returns listOf(TestData.historyDto(20, 1, 1))

        val result = repository.refreshTicketDetail(1)

        assertTrue(result.isSuccess)
        coVerify { ticketDao.upsert(TestData.ticket(1)) }
        coVerify { commentDao.deleteByTicket(1) }
        coVerify { commentDao.upsertAll(listOf(TestData.comment(10, 1, 3))) }
        coVerify { historyDao.deleteByTicket(1) }
        coVerify { historyDao.upsertAll(listOf(TestData.history(20, 1, 1))) }
    }

    @Test
    fun createTicket_sendsTrimmedDataAndReturnsServerId() = runTest {
        val draft = NewTicket("  Caja sin red  ", "  La caja 2 no conecta  ", " Tienda Centro ",
            TicketCategory.PHARMACY, Priority.HIGH)
        val expectedBody = CreateTicketBody("Caja sin red", "La caja 2 no conecta", "Tienda Centro",
            TicketCategory.PHARMACY, Priority.HIGH, TestData.camila.id)
        coEvery { api.createTicket(expectedBody) } returns TestData.ticketDto(8)

        val result = repository.createTicket(TestData.camila, draft)

        assertEquals(8L, result.getOrNull())
        coVerify { ticketDao.upsert(TestData.ticket(8)) }
    }

    @Test
    fun createTicket_serverValidationError_returnsServerMessage() = runTest {
        coEvery { api.createTicket(any()) } throws
                TestData.httpError(400, """{"status":400,"message":"Hay campos con errores"}""")

        val result = repository.createTicket(
            TestData.camila,
            NewTicket("Título", "Descripción", "Sucursal", TicketCategory.STORE, Priority.LOW)
        )

        assertEquals("Hay campos con errores", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { ticketDao.upsert(any()) }
    }

    @Test
    fun changeStatus_savesUpdatedTicketAndReloadsHistory() = runTest {
        coEvery { api.changeStatus(1, StatusChangeBody(TicketStatus.RESOLVED, TestData.diego.id)) } returns
                TestData.ticketDto(1, TicketStatus.RESOLVED)
        coEvery { api.getHistory(1) } returns listOf(TestData.historyDto(5, 1, 3))

        val result = repository.changeStatus(1, TicketStatus.RESOLVED, TestData.diego)

        assertTrue(result.isSuccess)
        coVerify { ticketDao.upsert(TestData.ticket(1, TicketStatus.RESOLVED)) }
        coVerify { historyDao.upsertAll(listOf(TestData.history(5, 1, 3))) }
    }

    @Test
    fun changeStatus_invalidTransition_returnsConflictMessage() = runTest {
        coEvery { api.changeStatus(any(), any()) } throws
                TestData.httpError(409, """{"message":"No se puede cambiar de Abierto a Resuelto"}""")

        val result = repository.changeStatus(1, TicketStatus.RESOLVED, TestData.diego)

        assertEquals("No se puede cambiar de Abierto a Resuelto", result.exceptionOrNull()?.message)
    }

    @Test
    fun assignToMe_sendsActorAsAssignee() = runTest {
        coEvery { api.assign(2, AssignBody(TestData.diego.id)) } returns
                TestData.ticketDto(2, TicketStatus.IN_PROGRESS, assigneeId = TestData.diego.id)
        coEvery { api.getHistory(2) } returns emptyList()

        val result = repository.assignToMe(2, TestData.diego)

        assertTrue(result.isSuccess)
        coVerify { ticketDao.upsert(TestData.ticket(2, TicketStatus.IN_PROGRESS, assigneeId = TestData.diego.id)) }
    }

    @Test
    fun addComment_savesCommentAndUpdatedTicket() = runTest {
        coEvery { api.addComment(1, CommentBody(TestData.camila.id, "Hola")) } returns TestData.commentDto(9, 1, 1)
        coEvery { api.getTicket(1) } returns TestData.ticketDto(1)

        val result = repository.addComment(1, TestData.camila, "  Hola  ")

        assertTrue(result.isSuccess)
        coVerify { commentDao.upsert(TestData.comment(9, 1, 1)) }
        coVerify { ticketDao.upsert(TestData.ticket(1)) }
    }

    @Test
    fun findTicket_readsFromRoom() = runTest {
        coEvery { ticketDao.findById(4) } returns TestData.ticket(4)

        assertEquals(TestData.ticket(4), repository.findTicket(4))
    }

    @Test
    fun updateTicket_sendsPutWithActor() = runTest {
        val draft = NewTicket("Nuevo título", "Nueva descripción", "Oficina", TicketCategory.SUPPLIER, Priority.CRITICAL)
        val body = UpdateTicketBody("Nuevo título", "Nueva descripción", "Oficina",
            TicketCategory.SUPPLIER, Priority.CRITICAL, TestData.camila.id)
        coEvery { api.updateTicket(6, body) } returns TestData.ticketDto(6)
        coEvery { api.getHistory(6) } returns listOf(TestData.historyDto(30, 6, 1))

        val result = repository.updateTicket(6, TestData.camila, draft)

        assertTrue(result.isSuccess)
        coVerify { ticketDao.upsert(TestData.ticket(6)) }
    }

    @Test
    fun deleteTicket_deletesInServerThenInRoom() = runTest {
        coEvery { api.deleteTicket(6) } just runs

        val result = repository.deleteTicket(6)

        assertTrue(result.isSuccess)
        coVerify { ticketDao.deleteById(6) }
    }

    @Test
    fun deleteTicket_rejectedByServer_keepsLocalTicket() = runTest {
        coEvery { api.deleteTicket(1) } throws
                TestData.httpError(409, """{"message":"Solo se pueden eliminar tickets en estado Abierto"}""")

        val result = repository.deleteTicket(1)

        assertEquals("Solo se pueden eliminar tickets en estado Abierto", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { ticketDao.deleteById(any()) }
    }

    @Test
    fun deleteComment_deletesInServerThenInRoom() = runTest {
        coEvery { api.deleteComment(1, 7) } just runs

        val result = repository.deleteComment(1, 7)

        assertTrue(result.isSuccess)
        coVerify { commentDao.deleteById(7) }
    }
}
