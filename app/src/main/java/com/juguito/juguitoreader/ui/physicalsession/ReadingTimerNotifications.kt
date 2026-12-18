package com.juguito.juguitoreader.ui.physicalsession

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.edit
import com.juguito.juguitoreader.MainActivity
import com.juguito.juguitoreader.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ReadingTimerNotifications @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val pending = context.getSharedPreferences("background_reading_timer", Context.MODE_PRIVATE)

    // elapsedRealtime includes sleep, but its origin changes after a reboot.
    private val bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    fun pendingBookId(): Int? {
        val id = pending.getInt("book", 0).takeIf { it > 0 } ?: return null
        if (pending.getInt("boot", -1) != bootCount) {
            clear()
            return null
        }
        return id
    }

    fun restore(bookId: Int): PhysicalReadingClock? {
        if (pendingBookId() != bookId) return null
        return PhysicalReadingClock(
            accumulatedMillis = pending.getLong("elapsed", 0L),
            startedAtMillis = pending.getLong("started", -1L).takeIf { it >= 0L }
        )
    }

    fun canNotify(): Boolean = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    fun background(bookId: Int, title: String, clock: PhysicalReadingClock) {
        if (!canNotify()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        pending.edit {
            putInt("book", bookId)
            putInt("boot", bootCount)
            putLong("elapsed", clock.accumulatedMillis)
            putLong("started", clock.startedAtMillis ?: -1L)
        }
        if (!clock.isRunning) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.session_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }
        manager.createNotificationChannel(channel)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openSession = PendingIntent.getActivity(
            context, NOTIFICATION_ID, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reading_timer)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.session_notification_text))
            .setContentIntent(openSession)
            .setCategory(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Notification.CATEGORY_STOPWATCH else Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(System.currentTimeMillis() - clock.elapsedAt(SystemClock.elapsedRealtime()))
            .setUsesChronometer(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun clear() {
        manager.cancel(NOTIFICATION_ID)
        pending.edit { clear() }
    }

    private companion object {
        const val CHANNEL_ID = "physical_reading_timer"
        const val NOTIFICATION_ID = 76
    }
}
