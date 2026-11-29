package com.openshelf.booktracker.notifications

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.WorkManager
import java.util.Calendar

/**
 * Schedules the daily reading reminder with [AlarmManager] so it fires at the exact
 * wall-clock time the user picked.
 *
 * The previous implementation used WorkManager's [androidx.work.OneTimeWorkRequest]
 * with an initial delay. WorkManager is deferrable by design — it batches, applies
 * backoff, and defers work in Doze / app-standby — so reminders could arrive hours
 * late or never when the user hadn't read yet. AlarmManager with
 * [AlarmManager.setExactAndAllowWhileIdle] fires at (or within a minute of) the set
 * time even while the device naps.
 */
object ReminderScheduler {

    const val ACTION_TICK = "com.openshelf.booktracker.action.FIRE_DAILY_REMINDER"

    private const val TICK_REQUEST_CODE = 2001

    /** Legacy WorkManager job name from older builds; cancelled during (re)schedule. */
    private const val LEGACY_WORK_NAME = "reading_reminder_worker"

    /** Arms an alarm for the next occurrence of [hour]:[minute] local time. */
    @SuppressLint("ScheduleExactAlarm")
    fun schedule(context: Context, hour: Int, minute: Int) {
        val triggerAt = nextTriggerMillis(hour, minute)
        val pending = tickPendingIntent(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        try {
            val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                alarmManager.canScheduleExactAlarms()

            if (canUseExact) {
                // Exact, fires during Doze with the device still idle.
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pending
                )
            } else {
                // Android 13+/14+ deny SCHEDULE_EXACT_ALARM by default for new
                // installs. setAlarmClock() is still exact and needs no permission —
                // at the cost of a small alarm icon while the reminder is armed.
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, pending),
                    pending
                )
            }
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the call.
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAt, pending),
                pending
            )
        }

        // Clean up anything a previous build left behind via WorkManager.
        WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(tickPendingIntent(context))
        WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
    }

    private fun tickPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            TICK_REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_TICK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }
}
