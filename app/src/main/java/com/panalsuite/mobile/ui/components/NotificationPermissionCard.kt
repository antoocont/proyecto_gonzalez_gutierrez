package com.panalsuite.mobile.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.panalsuite.mobile.PanalSuiteApp
import com.panalsuite.mobile.R
import com.panalsuite.mobile.util.NotificationPermissionPolicy
import com.panalsuite.mobile.util.NotificationPermissionStatus

private const val PREFS = "permissions"
private const val KEY_REQUESTED = "notifications_requested"

/**
 * Tarjeta del perfil que gestiona el permiso POST_NOTIFICATIONS:
 * concedido, sin pedir, denegado (se explica y se puede reintentar)
 * y denegado permanentemente (lleva a Ajustes).
 */
@Composable
fun NotificationPermissionCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context as? Activity
    var status by remember { mutableStateOf(currentStatus(context, activity)) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_REQUESTED, true) }
        status = currentStatus(context, activity)
    }

    // Al volver de Ajustes, el estado puede haber cambiado.
    LifecycleResumeEffect(Unit) {
        status = currentStatus(context, activity)
        onPauseOrDispose { }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "notification-permission"
        ) { current ->
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (current) {
                            NotificationPermissionStatus.GRANTED -> Icons.Outlined.NotificationsActive
                            NotificationPermissionStatus.PERMANENTLY_DENIED -> Icons.Outlined.NotificationsOff
                            else -> Icons.Outlined.Notifications
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.notifications_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(
                        when (current) {
                            NotificationPermissionStatus.GRANTED -> R.string.notifications_granted
                            NotificationPermissionStatus.NOT_REQUESTED -> R.string.notifications_not_requested
                            NotificationPermissionStatus.DENIED -> R.string.notifications_denied
                            NotificationPermissionStatus.PERMANENTLY_DENIED -> R.string.notifications_blocked
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (current) {
                    NotificationPermissionStatus.GRANTED -> OutlinedButton(
                        onClick = {
                            (context.applicationContext as PanalSuiteApp).container.ticketNotifier.sendTest()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.notifications_send_test)) }

                    NotificationPermissionStatus.NOT_REQUESTED,
                    NotificationPermissionStatus.DENIED -> Button(
                        onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.notifications_enable)) }

                    NotificationPermissionStatus.PERMANENTLY_DENIED -> Button(
                        onClick = { context.startActivity(notificationSettingsIntent(context)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.notifications_open_settings)) }
                }
            }
        }
    }
}

private fun currentStatus(context: Context, activity: Activity?): NotificationPermissionStatus {
    val canRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val permissionGranted = !canRequest || ContextCompat.checkSelfPermission(
        context, Manifest.permission.POST_NOTIFICATIONS
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val enabled = permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    val requestedBefore = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getBoolean(KEY_REQUESTED, false)
    val rationale = canRequest && activity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
    return NotificationPermissionPolicy.resolve(
        granted = enabled,
        canRequestAtRuntime = canRequest && !permissionGranted,
        requestedBefore = requestedBefore,
        shouldShowRationale = rationale
    )
}

private fun notificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
