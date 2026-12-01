package com.panalsuite.mobile.ui.screens.login

import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.panalsuite.mobile.R
import com.panalsuite.mobile.data.repository.AuthRepository
import com.panalsuite.mobile.data.repository.LoginResult
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.testutil.MainDispatcherRule
import com.panalsuite.mobile.testutil.TestData
import com.panalsuite.mobile.ui.MainViewModel
import com.panalsuite.mobile.ui.SessionState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test


class LoginAndSessionViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val authRepository = mockk<AuthRepository>(relaxed = true)

    @Test
    fun login_emptyFields_showValidationErrors() {
        val viewModel = LoginViewModel(authRepository)

        viewModel.onLoginClick()

        assertEquals(R.string.error_email_required, viewModel.uiState.value.emailError)
        assertEquals(R.string.error_password_required, viewModel.uiState.value.passwordError)
        coVerify(exactly = 0) { authRepository.login(any(), any()) }
    }

    @Test
    fun login_invalidFormat_showsSpecificErrors() {
        val viewModel = LoginViewModel(authRepository)

        viewModel.onEmailChange("camila@")
        viewModel.onPasswordChange("123")
        viewModel.onLoginClick()

        assertEquals(R.string.error_email_invalid, viewModel.uiState.value.emailError)
        assertEquals(R.string.error_password_too_short, viewModel.uiState.value.passwordError)
    }

    @Test
    fun demoAccount_fillsTheForm() {
        val viewModel = LoginViewModel(authRepository)

        viewModel.onDemoAccountSelected(DemoAccounts.all.first { it.role == Role.RESOLVER })

        assertEquals("diego.fuentes@panalsuite.test", viewModel.uiState.value.email)
        assertEquals(DemoAccounts.PASSWORD, viewModel.uiState.value.password)
    }

    @Test
    fun login_success_resetsTheForm() = runTest {
        coEvery { authRepository.login(any(), any()) } returns LoginResult.Success(TestData.camila)
        val viewModel = LoginViewModel(authRepository)

        viewModel.onEmailChange("camila.rojas@panalsuite.test")
        viewModel.onPasswordChange("Demo1234")
        viewModel.onLoginClick()

        assertEquals(LoginUiState(), viewModel.uiState.value)
    }

    @Test
    fun login_invalidCredentials_showsError() = runTest {
        coEvery { authRepository.login(any(), any()) } returns LoginResult.InvalidCredentials
        val viewModel = LoginViewModel(authRepository)

        viewModel.onEmailChange("camila.rojas@panalsuite.test")
        viewModel.onPasswordChange("Otra12345")
        viewModel.onLoginClick()

        assertTrue(viewModel.uiState.value.loginError)
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.onPasswordChange("Demo1234")
        assertFalse(viewModel.uiState.value.loginError)
        assertNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun login_serverUnavailable_showsMessage() = runTest {
        coEvery { authRepository.login(any(), any()) } returns
                LoginResult.Error("No se pudo conectar con el servidor.")
        val viewModel = LoginViewModel(authRepository)

        viewModel.onEmailChange("camila.rojas@panalsuite.test")
        viewModel.onPasswordChange("Demo1234")
        viewModel.onLoginClick()

        assertEquals("No se pudo conectar con el servidor.", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.loginError)

        viewModel.onEmailChange("diego.fuentes@panalsuite.test")
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun login_whileLoading_isIgnored() = runTest {
        val pending = CompletableDeferred<LoginResult>()
        coEvery { authRepository.login(any(), any()) } coAnswers { pending.await() }
        val viewModel = LoginViewModel(authRepository)
        viewModel.onEmailChange("camila.rojas@panalsuite.test")
        viewModel.onPasswordChange("Demo1234")

        viewModel.onLoginClick()
        viewModel.onLoginClick()
        pending.complete(LoginResult.InvalidCredentials)

        coVerify(exactly = 1) { authRepository.login(any(), any()) }
    }

    @Test
    fun session_followsTheCurrentUser() = runTest {
        val currentUser = MutableStateFlow<com.panalsuite.mobile.data.local.entity.UserEntity?>(null)
        every { authRepository.currentUser } returns currentUser
        val viewModel = MainViewModel(authRepository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.sessionState.collect {} }

        assertEquals(SessionState.LoggedOut, viewModel.sessionState.value)
        currentUser.value = TestData.diego
        assertEquals(SessionState.LoggedIn(TestData.diego), viewModel.sessionState.value)
    }

    @Test
    fun logout_callsRepository() = runTest {
        every { authRepository.currentUser } returns MutableStateFlow(null)
        val viewModel = MainViewModel(authRepository)

        viewModel.logout()

        coVerify { authRepository.logout() }
    }

    @Test
    fun factories_createViewModels() {
        every { authRepository.currentUser } returns MutableStateFlow(null)
        val extras = MutableCreationExtras()

        assertTrue(LoginViewModel.factory(authRepository).create(LoginViewModel::class.java, extras) is LoginViewModel)
        assertTrue(MainViewModel.factory(authRepository).create(MainViewModel::class.java, extras) is MainViewModel)
    }
}