package com.panalsuite.mobile.data.remote

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

class RemoteException(message: String) : Exception(message)

private data class ErrorBody(val message: String?)

private val gson = Gson()

const val MESSAGE_TIMEOUT = "El servidor tardó demasiado en responder. Intenta de nuevo."
const val MESSAGE_NO_CONNECTION =
    "No se pudo conectar con el servidor. Revisa que los microservicios estén encendidos " +
            "y que la app tenga el permiso de red local."
const val MESSAGE_UNEXPECTED = "Ocurrió un error inesperado. Intenta de nuevo."

suspend fun <T> apiCall(
    noConnectionMessage: String = MESSAGE_NO_CONNECTION,
    block: suspend () -> T
): Result<T> = try {
    Result.success(block())
} catch (exception: HttpException) {
    Result.failure(RemoteException(messageFrom(exception)))
} catch (exception: SocketTimeoutException) {
    Result.failure(RemoteException(MESSAGE_TIMEOUT))
} catch (exception: IOException) {
    Result.failure(RemoteException(noConnectionMessage))
}

internal fun messageFrom(exception: HttpException): String {
    val raw = try {
        exception.response()?.errorBody()?.string()
    } catch (ioException: IOException) {
        null
    }
    val serverMessage = try {
        raw?.let { gson.fromJson(it, ErrorBody::class.java)?.message }
    } catch (syntaxException: JsonSyntaxException) {
        null
    }
    return serverMessage?.takeIf { it.isNotBlank() } ?: "Error del servidor (${exception.code()})"
}

fun Throwable.toUserMessage(): String = (this as? RemoteException)?.message ?: MESSAGE_UNEXPECTED