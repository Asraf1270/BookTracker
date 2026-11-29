package com.openshelf.booktracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.openshelf.booktracker.BookTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives the alarm fired by [ReminderScheduler], checks whether the user has read
 * anything today and posts the reminder if not. It also re-arms the daily alarm on
 * boot / after manual clock or timezone changes so the reminder keeps working even
 * when the app hasn't been opened.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? BookTrackerApp ?: return
        val action = intent.action ?: return

        when (action) {
            ReminderScheduler.ACTION_TICK -> handleFire(context, app)
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> handleRearm(context, app)
        }
    }

    private fun handleFire(context: Context, app: BookTrackerApp) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = app.container.preferencesRepository.reminderSettings.first()
                if (settings.enabled) {
                    // "Read today" = any logged pages or any logged reading minutes.
                    // (Manual sessions with duration but zero page-delta count too.)
                    runCatching {
                        val pagesToday = app.container.bookRepository
                            .observeTodayPagesRead()
                            .first()
                        val secondsToday = app.container.bookRepository
                            .observeTodayDurationSeconds()
                            .first()
                        if (pagesToday == 0 && secondsToday == 0L) {
                            NotificationHelper.showReminder(context)
                        }
                    }

                    // Always arm tomorrow's alarm, even if the user already read, so
                    // a one-off query failure can never kill the daily chain.
                    ReminderScheduler.schedule(context, settings.hour, settings.minute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleRearm(context: Context, app: BookTrackerApp) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = app.container.preferencesRepository.reminderSettings.first()
                if (settings.enabled) {
                    ReminderScheduler.schedule(context, settings.hour, settings.minute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
