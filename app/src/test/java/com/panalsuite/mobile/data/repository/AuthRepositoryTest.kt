package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.local.SessionManager
import com.panalsuite.mobile.data.local.dao.UserDao
import com.panalsuite.mobile.data.remote.MESSAGE_NO_CONNECTION
import com.panalsuite.mobile.data.remote.MESSAGE_TIMEOUT
import com.panalsuite.mobile.data.remote.user.LoginBody
import com.panalsuite.mobile.data.remote.user.UserApi
import com.panalsuite.mobile.data.remote.user.UserDto
import com.panalsuite.mobile.data.remote.user.toEntity
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Prueba el inicio de sesión contra user-service. UserApi (Retrofit), UserDao (Room)
 * y SessionManager (DataStore) se simulan con MockK.
 */
class AuthRepositoryTest {

    private val userDao = mockk<UserDao>(relaxed = true)
    private val sessionManager = mockk<SessionManager>(relaxed = true)
    private val userApi = mockk<UserApi>()
    private var databaseReadyCalls = 0

    private val camilaDto = UserDto(1, "Camila Rojas", "camila.rojas@panalsuite.test", Role.REQUESTER, "Tiendas")
    private val diegoDto = UserDto(3, "Diego Fuentes", "diego.fuentes@panalsuite.test", Role.RESOLVER, "Soporte TI")

    private val repository = AuthRepository(
        userDao = userDao,
        sessionManager = sessionManager,
        userApi = userApi,
        awaitDatabaseReady = { databaseReadyCalls++ }
    )

    @Test
    fun login_validCredentials_savesUsersAndSession() = runTest {
        coEvery { userApi.login(LoginBody("camila.rojas@panalsuite.test", "Demo1234")) } returns camilaDto
        coEvery { userApi.getUsers() } returns listOf(camilaDto, diegoDto)

        val result = repository.login("  Camila.Rojas@panalsuite.test ", "Demo1234")

        assertEquals(LoginResult.Success(camilaDto.toEntity()), result)
        assertEquals(1, databaseReadyCalls)
        coVerify { userDao.upsertAll(listOf(camilaDto.toEntity(), diegoDto.toEntity())) }
        coVerify { sessionManager.saveSession(1) }
    }

    @Test
    fun login_unauthorized_returnsInvalidCredentials() = runTest {
        coEvery { userApi.login(any()) } throws
                TestData.httpError(401, """{"status":401,"message":"Correo o contraseña incorrectos"}""")

        val result = repository.login("camila.rojas@panalsuite.test", "Otra1234")

        assertEquals(LoginResult.InvalidCredentials, result)
        coVerify(exactly = 0) { sessionManager.saveSession(any()) }
    }

    @Test
    fun login_validationError_returnsServerMessage() = runTest {
        coEvery { userApi.login(any()) } throws
                TestData.httpError(400, """{"status":400,"message":"Hay campos con errores"}""")

        val result = repository.login("x@y.cl", "12345678")

        assertEquals(LoginResult.Error("Hay campos con errores"), result)
    }

    @Test
    fun login_withoutConnection_returnsFriendlyError() = runTest {
        coEvery { userApi.login(any()) } throws IOException()

        assertEquals(LoginResult.Error(MESSAGE_NO_CONNECTION), repository.login("a@b.cl", "12345678"))
    }

    @Test
    fun login_timeout_returnsTimeoutMessage() = runTest {
        coEvery { userApi.login(any()) } throws SocketTimeoutException()

        assertEquals(LoginResult.Error(MESSAGE_TIMEOUT), repository.login("a@b.cl", "12345678"))
    }

    @Test
    fun userDto_mapsToEntityWithoutPassword() {
        val entity = diegoDto.toEntity()

        assertEquals(3L, entity.id)
        assertEquals(Role.RESOLVER, entity.role)
        assertEquals("", entity.passwordHash)
    }

    @Test
    fun currentUser_followsTheSavedSession() = runTest {
        every { sessionManager.userId } returns flowOf(1L)
        coEvery { userDao.findById(1) } returns TestData.camila

        val repositoryWithSession = AuthRepository(userDao, sessionManager, userApi) {}

        assertEquals(TestData.camila, repositoryWithSession.currentUser.first())
    }

    @Test
    fun currentUser_isNullWithoutSession() = runTest {
        every { sessionManager.userId } returns flowOf(null)

        val repositoryWithoutSession = AuthRepository(userDao, sessionManager, userApi) {}

        assertNull(repositoryWithoutSession.currentUser.first())
    }

    @Test
    fun logout_clearsSession() = runTest {
        repository.logout()

        coVerify { sessionManager.clearSession() }
    }
}
