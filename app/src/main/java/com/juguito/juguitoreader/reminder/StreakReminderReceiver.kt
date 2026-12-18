package com.juguito.juguitoreader.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class StreakReminderReceiver : BroadcastReceiver() {
    @Inject internal lateinit var reminders: StreakReminders

    override fun onReceive(context: Context, intent: Intent) {
        val scheduledAt = when (intent.action) {
            ACTION_REMIND -> intent.getLongExtra(EXTRA_NOON, -1L)
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> null
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000L) { reminders.refresh(scheduledAt) }
            } finally {
                pending.finish()
            }
        }
    }

    internal companion object {
        const val ACTION_REMIND = "com.juguito.juguitoreader.STREAK_REMINDER"
        const val EXTRA_NOON = "scheduled_noon"
    }
}
