package com.panalsuite.mobile.util

enum class NotificationPermissionStatus {
    GRANTED,
    NOT_REQUESTED,
    DENIED,
    PERMANENTLY_DENIED
}

/**
 * Decide en qué estado está el permiso de notificaciones. Android no informa directamente
 * si el usuario lo bloqueó: se deduce de si ya se pidió y de shouldShowRequestPermissionRationale.
 */
object NotificationPermissionPolicy {

    fun resolve(
        granted: Boolean,
        canRequestAtRuntime: Boolean,
        requestedBefore: Boolean,
        shouldShowRationale: Boolean
    ): NotificationPermissionStatus = when {
        granted -> NotificationPermissionStatus.GRANTED
        !canRequestAtRuntime -> NotificationPermissionStatus.PERMANENTLY_DENIED
        !requestedBefore -> NotificationPermissionStatus.NOT_REQUESTED
        shouldShowRationale -> NotificationPermissionStatus.DENIED
        else -> NotificationPermissionStatus.PERMANENTLY_DENIED
    }
}
