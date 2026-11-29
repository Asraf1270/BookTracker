package com.openshelf.booktracker

import android.app.Application
import com.openshelf.booktracker.data.local.entity.BookEntity
import com.openshelf.booktracker.data.local.entity.ReadingStatus
import com.openshelf.booktracker.di.AppContainer
import com.openshelf.booktracker.notifications.NotificationHelper
import com.openshelf.booktracker.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.time.LocalDate

class BookTrackerApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Create the notification channel up front so it exists before WorkManager fires
        NotificationHelper.ensureChannel(this)

        // Seed sample data — DEBUG builds only
        if (BuildConfig.DEBUG) {
            appScope.launch {
                val existing = container.bookRepository.observeAllBooks().firstOrNull()
                if (existing.isNullOrEmpty()) {
                    seedIfEmpty()
                }
            }
        }

        // Re-arm the reminder if the user had it enabled
        scheduleReminderIfEnabled()
    }

    private fun scheduleReminderIfEnabled() {
        appScope.launch {
            val settings = container.preferencesRepository.reminderSettings.firstOrNull()
                ?: return@launch
            if (settings.enabled) {
                scheduleReminder(settings.hour, settings.minute)
            }
        }
    }

    /**
     * Arms a daily reminder that fires at the next occurrence of
     * [hour]:[minute] local time. Uses AlarmManager (exact where permitted) so the
     * notification arrives at the requested time; the receiver re-arms it daily and
     * on boot.
     */
    fun scheduleReminder(hour: Int, minute: Int) {
        ReminderScheduler.schedule(this, hour, minute)
    }

    fun cancelReminder() {
        ReminderScheduler.cancel(this)
    }

    fun refreshWidget() {
        androidx.work.WorkManager.getInstance(this)
            .enqueue(
                androidx.work.OneTimeWorkRequestBuilder<com.openshelf.booktracker.widget.WidgetUpdateWorker>()
                    .build()
            )
    }
    
    private suspend fun seedIfEmpty() {
        val repo = container.bookRepository
        repo.addBook(
            BookEntity(
                title = "The Pragmatic Programmer",
                author = "Hunt & Thomas",
                totalPages = 352,
                currentPage = 120,
                genre = "Software",
                coverColor = 0xFF6750A4,
                status = ReadingStatus.CURRENTLY_READING
            )
        )
        repo.addBook(
            BookEntity(
                title = "Atomic Habits",
                author = "James Clear",
                totalPages = 320,
                currentPage = 320,
                genre = "Self-help",
                coverColor = 0xFF00897B,
                status = ReadingStatus.COMPLETED,
                rating = 4.5f,
                finishDate = LocalDate.now().minusDays(3)
            )
        )
        repo.addBook(
            BookEntity(
                title = "Deep Work",
                author = "Cal Newport",
                totalPages = 296,
                currentPage = 0,
                genre = "Productivity",
                coverColor = 0xFFD81B60,
                status = ReadingStatus.WANT_TO_READ
            )
        )
    }
}