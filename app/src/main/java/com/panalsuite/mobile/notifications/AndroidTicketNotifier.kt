package com.panalsuite.mobile.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.panalsuite.mobile.MainActivity
import com.panalsuite.mobile.R
import com.panalsuite.mobile.domain.model.TicketStatus

/** Recurso nativo: muestra notificaciones del sistema usando NotificationManager. */
class AndroidTicketNotifier(private val context: Context) : TicketEventNotifier {

    init {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun ticketCreated(ticketId: Long, title: String) {
        show(
            id = ticketId,
            title = context.getString(R.string.notification_ticket_created, ticketId),
            text = title
        )
    }

    override fun ticketStatusChanged(ticketId: Long, title: String, status: TicketStatus) {
        show(
            id = ticketId,
            title = context.getString(R.string.notification_status_changed, ticketId, status.label),
            text = title
        )
    }

    fun sendTest() {
        show(
            id = TEST_ID,
            title = context.getString(R.string.notification_test_title),
            text = context.getString(R.string.notification_test_text)
        )
    }

    fun canNotify(): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun show(id: Long, title: String, text: String) {
        if (!canNotify()) return
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id.toInt(), notification)
        } catch (exception: SecurityException) {
            // El permiso se revocó justo ahora: no se muestra nada y la app sigue funcionando.
        }
    }

    private companion object {
        const val CHANNEL_ID = "ticket_updates"
        const val TEST_ID = 0L
    }
}
