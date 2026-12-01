package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.local.SessionManager
import com.panalsuite.mobile.data.local.dao.UserDao
import com.panalsuite.mobile.testutil.TestData
import com.panalsuite.mobile.util.PasswordHasher
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test



class AuthRepositoryTest {

    private val userDao = mockk<UserDao>()
    private val sessionManager = mockk<SessionManager>(relaxed = true)
    private var databaseReadyCalls = 0
    private val camila = TestData.camila.copy(passwordHash = PasswordHasher.hash("Demo1234"))

    private val repository = AuthRepository(
        userDao = userDao,
        sessionManager = sessionManager,
        awaitDatabaseReady = { databaseReadyCalls++ }
    )

    @Test
    fun login_withValidCredentials_savesSession() = runTest {
        coEvery { userDao.findByEmail("camila.rojas@panalsuite.test") } returns camila

        val result = repository.login("  Camila.Rojas@panalsuite.test ", "Demo1234")

        assertEquals(LoginResult.Success(camila), result)
        assertEquals(1, databaseReadyCalls)
        coVerify { sessionManager.saveSession(camila.id) }
    }

    @Test
    fun login_withWrongPassword_isRejected() = runTest {
        coEvery { userDao.findByEmail(any()) } returns camila

        val result = repository.login("camila.rojas@panalsuite.test", "Otra1234")

        assertEquals(LoginResult.InvalidCredentials, result)
        coVerify(exactly = 0) { sessionManager.saveSession(any()) }
    }

    @Test
    fun login_withUnknownEmail_isRejected() = runTest {
        coEvery { userDao.findByEmail(any()) } returns null

        val result = repository.login("nadie@panalsuite.test", "Demo1234")

        assertTrue(result is LoginResult.InvalidCredentials)
    }

    @Test
    fun currentUser_followsTheSavedSession() = runTest {
        every { sessionManager.userId } returns flowOf(camila.id)
        coEvery { userDao.findById(camila.id) } returns camila

        val repositoryWithSession = AuthRepository(userDao, sessionManager) {}

        assertEquals(camila, repositoryWithSession.currentUser.first())
    }

    @Test
    fun currentUser_isNullWithoutSession() = runTest {
        every { sessionManager.userId } returns flowOf(null)

        val repositoryWithoutSession = AuthRepository(userDao, sessionManager) {}

        assertNull(repositoryWithoutSession.currentUser.first())
    }

    @Test
    fun logout_clearsSession() = runTest {
        repository.logout()

        coVerify { sessionManager.clearSession() }
    }
}