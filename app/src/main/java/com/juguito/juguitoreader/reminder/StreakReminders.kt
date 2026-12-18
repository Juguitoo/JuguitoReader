package com.juguito.juguitoreader.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.juguito.juguitoreader.MainActivity
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.repository.SettingsRepository
import com.juguito.juguitoreader.domain.usecase.dailyReading.GetDailyReadingsUseCase
import com.juguito.juguitoreader.domain.usecase.stats.streakReminderStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

internal const val STREAK_CHANNEL = "reading_streak"

private fun NotificationManager.allowsStreakChannel(): Boolean =
    areNotificationsEnabled() && getNotificationChannel(STREAK_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

internal fun Context.canPostStreakReminder(): Boolean =
    (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        getSystemService(NotificationManager::class.java).allowsStreakChannel()

@Singleton
internal class StreakReminders @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val readings: GetDailyReadingsUseCase
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val history = context.getSharedPreferences(STREAK_CHANNEL, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    suspend fun observe() {
        settings.streakReminderFlow.distinctUntilChanged()
            .catch { Log.e(TAG, "Cannot observe reminder preference", it) }
            .collectLatest { enabled ->
                if (!enabled) {
                    refresh()
                    return@collectLatest
                }
                readings()
                    .catch { Log.e(TAG, "Cannot observe reading days", it) }
                    .collect { rows -> updateSchedule(null, rows) }
            }
    }

    // Only the alarm can publish. Startup, writes and system broadcasts just reconcile the schedule.
    suspend fun refresh(scheduledAt: Long? = null) = updateSchedule(scheduledAt, null)

    private suspend fun updateSchedule(scheduledAt: Long?, observed: List<DailyReading>?) {
        try {
            mutex.withLock { reconcile(scheduledAt, observed) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(TAG, "Could not update the reading reminder", error)
        }
    }

    private suspend fun reconcile(scheduledAt: Long?, observed: List<DailyReading>?) {
        if (!settings.streakReminderFlow.first() || !context.canPostStreakReminder()) {
            cancel()
            return
        }
        // Alarm delivery always reads Room here, independently of any earlier observation.
        val rows = observed ?: readings().first()
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        val noon = today.atTime(LocalTime.NOON).atZone(now.zone)
        val status = streakReminderStatus(rows, today)
        val alreadySent = history.getString(LAST_DAY, null) == today.toString()
        if (!status.eligible || !alreadySent) notifications.cancel(ID)
        if (status.readToday) {
            schedule(noon.plusDays(1))
            return
        }
        if (!status.eligible || alreadySent) {
            alarms.cancel(alarmIntent())
            return
        }
        when {
            now.isBefore(noon) -> schedule(noon)
            now.hour != 12 -> alarms.cancel(alarmIntent())
            scheduledAt == noon.toInstant().toEpochMilli() -> {
                // Never let an app restart publish or replace an alarm waiting for delivery.
                if (settings.streakReminderFlow.first() && post(status.streak, now)) {
                    history.edit().putString(LAST_DAY, today.toString()).commit()
                }
            }
        }
    }

    private fun alarmIntent(noon: Long = 0L): PendingIntent {
        val intent = Intent(context, StreakReminderReceiver::class.java)
            .setAction(StreakReminderReceiver.ACTION_REMIND)
            .putExtra(StreakReminderReceiver.EXTRA_NOON, noon)
        return PendingIntent.getBroadcast(context, ID, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun schedule(noon: ZonedDateTime) {
        val at = noon.toInstant().toEpochMilli()
        alarms.setWindow(AlarmManager.RTC_WAKEUP, at, AlarmManager.INTERVAL_FIFTEEN_MINUTES, alarmIntent(at))
    }

    private fun cancel() {
        alarms.cancel(alarmIntent())
        notifications.cancel(ID)
    }

    private fun post(days: Int, now: ZonedDateTime): Boolean {
        val title = context.getString(R.string.streak_reminder_title)
        notifications.createNotificationChannel(NotificationChannel(STREAK_CHANNEL, title, NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val notification = Notification.Builder(context, STREAK_CHANNEL)
            .setSmallIcon(R.drawable.ic_streak_reminder)
            .setContentTitle(title)
            .setContentText(context.resources.getQuantityString(R.plurals.streak_reminder_message, days, days))
            .setContentIntent(PendingIntent.getActivity(context, ID, open, PendingIntent.FLAG_IMMUTABLE))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(midnight.toInstant().toEpochMilli() - now.toInstant().toEpochMilli())
            .build()
        if (!notifications.allowsStreakChannel()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        notifications.notify(ID, notification)
        return true
    }

    private companion object {
        const val TAG = "StreakReminders"
        const val ID = 77
        const val LAST_DAY = "last_notified_day"
    }
}
