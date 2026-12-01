package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.local.SessionManager
import com.panalsuite.mobile.data.local.dao.UserDao
import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.data.remote.MESSAGE_NO_CONNECTION
import com.panalsuite.mobile.data.remote.MESSAGE_TIMEOUT
import com.panalsuite.mobile.data.remote.messageFrom
import com.panalsuite.mobile.data.remote.user.LoginBody
import com.panalsuite.mobile.data.remote.user.UserApi
import com.panalsuite.mobile.data.remote.user.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

sealed interface LoginResult {
    data class Success(val user: UserEntity) : LoginResult
    data object InvalidCredentials : LoginResult
    data class Error(val message: String) : LoginResult
}

/**
 * Inicio de sesión contra user-service: el servidor valida el correo y la contraseña (BCrypt).
 * Si es correcto, se guardan los usuarios en Room (para mostrar nombres sin conexión)
 * y el id del usuario en DataStore (sesión).
 */
class AuthRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager,
    private val userApi: UserApi,
    private val awaitDatabaseReady: suspend () -> Unit
) {

    val currentUser: Flow<UserEntity?> = sessionManager.userId.map { userId ->
        userId?.let { userDao.findById(it) }
    }

    suspend fun login(email: String, password: String): LoginResult {
        awaitDatabaseReady()
        return try {
            val user = userApi.login(LoginBody(email.trim().lowercase(), password))
            userDao.upsertAll(userApi.getUsers().map { it.toEntity() })
            userDao.upsertAll(listOf(user.toEntity()))
            sessionManager.saveSession(user.id)
            LoginResult.Success(user.toEntity())
        } catch (exception: HttpException) {
            if (exception.code() == HTTP_UNAUTHORIZED) {
                LoginResult.InvalidCredentials
            } else {
                LoginResult.Error(messageFrom(exception))
            }
        } catch (exception: SocketTimeoutException) {
            LoginResult.Error(MESSAGE_TIMEOUT)
        } catch (exception: IOException) {
            LoginResult.Error(MESSAGE_NO_CONNECTION)
        }
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
    }
}