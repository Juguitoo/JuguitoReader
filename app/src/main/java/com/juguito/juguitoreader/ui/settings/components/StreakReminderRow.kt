package com.juguito.juguitoreader.ui.settings.components

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.reminder.STREAK_CHANNEL
import com.juguito.juguitoreader.reminder.canPostStreakReminder

@Composable
internal fun StreakReminderRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.canPostStreakReminder()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    var enableOnReturn by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        allowed = context.canPostStreakReminder()
        if (enableOnReturn && allowed) onChange(true)
        enableOnReturn = false
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = context.canPostStreakReminder()
        if (granted && allowed) onChange(true)
    }

    fun openSettings() {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelBlocked = manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(STREAK_CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
        val action = if (channelBlocked) Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS
        val intent = Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        if (channelBlocked) intent.putExtra(Settings.EXTRA_CHANNEL_ID, STREAK_CHANNEL)
        context.startActivity(intent)
    }

    SettingsSwitchRow(
        icon = Icons.Default.LocalFireDepartment,
        title = stringResource(R.string.streak_reminder_title),
        subtitle = stringResource(R.string.streak_reminder_description),
        checked = checked,
        enabled = true,
        onCheckedChange = { enable ->
            when {
                !enable -> onChange(false)
                context.canPostStreakReminder() -> onChange(true)
                !requested && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED -> {
                    requested = true
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                else -> {
                    enableOnReturn = true
                    openSettings()
                }
            }
        }
    )
    if (!allowed && (checked || requested)) {
        SettingsActionRow(
            icon = Icons.Default.Notifications,
            title = stringResource(R.string.streak_reminder_settings),
            subtitle = stringResource(R.string.streak_reminder_blocked),
            onClick = {
                enableOnReturn = !checked
                openSettings()
            },
            enabled = true
        )
    }
}
