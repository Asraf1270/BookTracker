package com.openshelf.booktracker.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.openshelf.booktracker.BookTrackerApp
import com.openshelf.booktracker.MainActivity
import com.openshelf.booktracker.R
import com.openshelf.booktracker.data.local.entity.BookEntity
import com.openshelf.booktracker.data.local.entity.ReadingStatus
import com.openshelf.booktracker.data.repository.BookRepository
import com.openshelf.booktracker.data.repository.ReadingGoals
import com.openshelf.booktracker.ui.theme.DarkColorScheme
import com.openshelf.booktracker.ui.theme.LightColorScheme
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate

class ReadingWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(110.dp, 48.dp)
        private val MEDIUM_SIZE = DpSize(220.dp, 56.dp)
        private val EXPANDED_SIZE = DpSize(220.dp, 120.dp)
        private val TALL_SIZE = DpSize(240.dp, 160.dp)

        private val WidgetColors = ColorProviders(
            light = LightColorScheme,
            dark = DarkColorScheme
        )
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, MEDIUM_SIZE, EXPANDED_SIZE, TALL_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as BookTrackerApp
        val repo = app.container.bookRepository
        val prefs = app.container.preferencesRepository

        val streak = computeStreak(repo)
        val todayPages = repo.observeTodayPagesRead().firstOrNull() ?: 0
        val todayMinutes = ((repo.observeTodayDurationSeconds().firstOrNull() ?: 0L) / 60L).toInt()
        val goals = prefs.goals.firstOrNull() ?: ReadingGoals()
        val currentBook = repo.observeBooksByStatus(ReadingStatus.CURRENTLY_READING)
            .firstOrNull()
            ?.firstOrNull()
        val weekDays = loadLast7Days(repo)

        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val dailyGoalProgress = when {
            goals.dailyPageGoal > 0 -> todayPages.toFloat() / goals.dailyPageGoal.toFloat()
            todayPages > 0 -> 1f
            else -> 0f
        }

        val ringBitmap = WidgetArtRenderer.renderProgressRing(
            progress = dailyGoalProgress,
            isDark = isDark
        )
        val bookProgressBitmap = currentBook?.let {
            WidgetArtRenderer.renderLinearProgress(
                progress = it.progressFraction,
                isDark = isDark
            )
        }
        val bookCoverBitmap = currentBook?.let {
            WidgetArtRenderer.renderBookCover(
                coverColor = it.coverColor,
                coverImageUri = it.coverImageUri,
                isDark = isDark
            )
        }
        val weekStripBitmap = WidgetArtRenderer.renderWeekStrip(
            dayPages = weekDays,
            isDark = isDark
        )

        val data = WidgetUiData(
            streak = streak,
            todayPages = todayPages,
            todayMinutes = todayMinutes,
            goals = goals,
            currentBook = currentBook,
            ringBitmap = ringBitmap,
            bookProgressBitmap = bookProgressBitmap,
            bookCoverBitmap = bookCoverBitmap,
            weekStripBitmap = weekStripBitmap
        )

        provideContent {
            GlanceTheme(colors = WidgetColors) {
                WidgetContent(data)
            }
        }
    }

    private suspend fun computeStreak(repo: BookRepository): Int {
        val days = repo.observeDistinctReadingDays().firstOrNull() ?: emptyList()
        if (days.isEmpty()) return 0
        val parsed = days.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .sortedDescending()
        if (parsed.isEmpty()) return 0
        val today = LocalDate.now()
        var cursor = today
        if (parsed.first() == today.minusDays(1)) cursor = today.minusDays(1)
        else if (parsed.first() != today) return 0
        var streak = 0
        for (d in parsed) {
            if (d == cursor) {
                streak++
                cursor = cursor.minusDays(1)
            } else if (d < cursor) {
                break
            }
        }
        return streak
    }

    private suspend fun loadLast7Days(repo: BookRepository): List<Int> {
        val aggregates = repo.observeReadingDaysLastYear().firstOrNull().orEmpty()
        val byDay = aggregates.associate { it.day to it.pages }
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong()).toString()
            byDay[date] ?: 0
        }
    }

    @Composable
    private fun WidgetContent(data: WidgetUiData) {
        val size = LocalSize.current
        val context = LocalContext.current

        val statsIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_STATS, true)
        }

        val bookIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.currentBook?.let { putExtra(MainActivity.EXTRA_BOOK_ID, it.id) }
        }

        when {
            size.height < 95.dp && size.width < 195.dp -> {
                CompactWidget(data = data, onOpenStats = statsIntent)
            }
            size.height < 110.dp -> {
                MediumWidget(data = data, onOpenStats = statsIntent, onOpenBook = bookIntent)
            }
            else -> {
                ExpandedWidget(
                    data = data,
                    showWeekStrip = size.height >= 150.dp,
                    onOpenStats = statsIntent,
                    onOpenBook = bookIntent
                )
            }
        }
    }

    @Composable
    private fun CompactWidget(
        data: WidgetUiData,
        onOpenStats: Intent
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ImageProvider(R.drawable.widget_bg_outer))
                .clickable(actionStartActivity(onOpenStats))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_bg_streak_pill))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_flame),
                    contentDescription = null,
                    modifier = GlanceModifier.size(13.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(Color.White))
                )
                Spacer(GlanceModifier.width(4.dp))
                Text(
                    text = "${data.streak}d",
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = ColorProvider(Color.White)
                    )
                )
            }

            Spacer(GlanceModifier.width(8.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                val pagesLabel = if (data.goals.dailyPageGoal > 0) {
                    "${data.todayPages}/${data.goals.dailyPageGoal}p"
                } else {
                    "${data.todayPages} pgs"
                }
                Text(
                    text = pagesLabel,
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = GlanceTheme.colors.onSurface
                    )
                )
                Text(
                    text = if (data.todayPages > 0) "today" else "start today",
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 10.sp,
                        color = GlanceTheme.colors.onSurfaceVariant
                    )
                )
            }
        }
    }

    @Composable
    private fun MediumWidget(
        data: WidgetUiData,
        onOpenStats: Intent,
        onOpenBook: Intent
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ImageProvider(R.drawable.widget_bg_outer))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Streak pill
            Row(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_bg_streak_pill))
                    .clickable(actionStartActivity(onOpenStats))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_flame),
                    contentDescription = null,
                    modifier = GlanceModifier.size(15.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(Color.White))
                )
                Spacer(GlanceModifier.width(5.dp))
                Text(
                    text = "${data.streak}",
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = ColorProvider(Color.White)
                    )
                )
                Spacer(GlanceModifier.width(3.dp))
                Text(
                    text = if (data.streak == 1) "day" else "days",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = ColorProvider(Color(0xE6FFFFFF))
                    )
                )
            }

            Spacer(GlanceModifier.width(10.dp))

            // Middle: Current book or daily invitation
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(onOpenBook)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (data.currentBook != null && data.bookProgressBitmap != null) {
                    Text(
                        text = data.currentBook.title,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Image(
                        provider = ImageProvider(data.bookProgressBitmap),
                        contentDescription = null,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(5.dp)
                    )
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = "${data.currentBook.progressPercent}% · p.${data.currentBook.currentPage}/${data.currentBook.totalPages}",
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = GlanceTheme.colors.onSurfaceVariant
                        )
                    )
                } else {
                    Text(
                        text = "Open your shelf",
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                    Text(
                        text = "Pick a book to track",
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 11.sp,
                            color = GlanceTheme.colors.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(GlanceModifier.width(10.dp))

            // Right: Today's ring
            Box(
                modifier = GlanceModifier
                    .size(40.dp)
                    .clickable(actionStartActivity(onOpenStats)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(data.ringBitmap),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize()
                )
                Text(
                    text = "${data.todayPages}",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = GlanceTheme.colors.onSurface
                    )
                )
            }
        }
    }

    @Composable
    private fun ExpandedWidget(
        data: WidgetUiData,
        showWeekStrip: Boolean,
        onOpenStats: Intent,
        onOpenBook: Intent
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ImageProvider(R.drawable.widget_bg_outer))
                .padding(14.dp)
        ) {
            // Top editorial header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(onOpenBook)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_book),
                        contentDescription = null,
                        modifier = GlanceModifier.size(14.dp),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.tertiary)
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Text(
                        text = if (data.currentBook != null) "CURRENTLY READING" else "READING INSIGHTS",
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.tertiary
                        )
                    )
                }

                // Streak badge pill
                Row(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_bg_streak_pill))
                        .clickable(actionStartActivity(onOpenStats))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_flame),
                        contentDescription = null,
                        modifier = GlanceModifier.size(13.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(Color.White))
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = if (data.streak > 0) {
                            "${data.streak} day${if (data.streak == 1) "" else "s"}"
                        } else {
                            "0 days"
                        },
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(Color.White)
                        )
                    )
                }
            }

            Spacer(GlanceModifier.height(10.dp))

            // Main content split: Current Book Card (left) + Today's Ring Card (right)
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left card: Current Book
                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(ImageProvider(R.drawable.widget_bg_inner_card))
                        .clickable(actionStartActivity(onOpenBook))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (data.currentBook != null &&
                        data.bookCoverBitmap != null &&
                        data.bookProgressBitmap != null
                    ) {
                        Image(
                            provider = ImageProvider(data.bookCoverBitmap),
                            contentDescription = data.currentBook.title,
                            modifier = GlanceModifier
                                .width(36.dp)
                                .height(52.dp)
                        )
                        Spacer(GlanceModifier.width(10.dp))
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = data.currentBook.title,
                                maxLines = 2,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif,
                                    color = GlanceTheme.colors.onSurface
                                )
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = data.currentBook.author,
                                maxLines = 1,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    color = GlanceTheme.colors.onSurfaceVariant
                                )
                            )
                            Spacer(GlanceModifier.height(6.dp))
                            Image(
                                provider = ImageProvider(data.bookProgressBitmap),
                                contentDescription = null,
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                            )
                            Spacer(GlanceModifier.height(3.dp))
                            Text(
                                text = "${data.currentBook.progressPercent}% · ${data.currentBook.currentPage}/${data.currentBook.totalPages}p",
                                maxLines = 1,
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = GlanceTheme.colors.primary
                                )
                            )
                        }
                    } else {
                        Column(
                            modifier = GlanceModifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "An open shelf",
                                maxLines = 1,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif,
                                    color = GlanceTheme.colors.onSurface
                                )
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = "Tap to start a book",
                                maxLines = 1,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    color = GlanceTheme.colors.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Spacer(GlanceModifier.width(10.dp))

                // Right card: Today's progress ring
                Column(
                    modifier = GlanceModifier
                        .width(92.dp)
                        .fillMaxHeight()
                        .background(ImageProvider(R.drawable.widget_bg_inner_card))
                        .clickable(actionStartActivity(onOpenStats))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = GlanceModifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(data.ringBitmap),
                            contentDescription = null,
                            modifier = GlanceModifier.fillMaxSize()
                        )
                        Text(
                            text = "${data.todayPages}",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                color = GlanceTheme.colors.onSurface
                            )
                        )
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    val goalSubtitle = when {
                        data.goals.dailyPageGoal > 0 -> "of ${data.goals.dailyPageGoal} pgs"
                        data.todayMinutes > 0 -> "pgs · ${data.todayMinutes}m"
                        else -> "pages today"
                    }
                    Text(
                        text = goalSubtitle,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = GlanceTheme.colors.onSurfaceVariant
                        )
                    )
                }
            }

            if (showWeekStrip) {
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity(onOpenStats))
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Last 7 days",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = GlanceTheme.colors.onSurfaceVariant
                        )
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Image(
                        provider = ImageProvider(data.weekStripBitmap),
                        contentDescription = null,
                        modifier = GlanceModifier
                            .width(114.dp)
                            .height(12.dp)
                    )
                }
            }
        }
    }
}

private data class WidgetUiData(
    val streak: Int,
    val todayPages: Int,
    val todayMinutes: Int,
    val goals: ReadingGoals,
    val currentBook: BookEntity?,
    val ringBitmap: Bitmap,
    val bookProgressBitmap: Bitmap?,
    val bookCoverBitmap: Bitmap?,
    val weekStripBitmap: Bitmap
)
