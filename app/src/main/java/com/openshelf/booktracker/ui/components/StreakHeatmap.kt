package com.openshelf.booktracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.openshelf.booktracker.data.local.dao.SessionDao
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

@Composable
fun StreakHeatmap(
    days: List<SessionDao.DayAggregate>,
    modifier: Modifier = Modifier
) {
    val byDay = days.associateBy { it.day }

    val today = LocalDate.now()
    val startOfWindow = today.minusWeeks(52)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val totalDays = ChronoUnit.DAYS.between(startOfWindow, today).toInt() + 1
    val totalWeeks = (totalDays + 6) / 7

    // GitHub-style green palette captured OUTSIDE Canvas blocks
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val emptyColor = if (isDark) Color(0xFF161B22) else Color(0xFFEBEDF0)
    val baseColor  = if (isDark) Color(0xFF39D353) else Color(0xFF216E39)
    val todayBorder = baseColor
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    // 5-step intensity buckets — matches GitHub model
    val levelColors = listOf(
        emptyColor,                                   // 0 pages
        if (isDark) Color(0xFF0E4429) else Color(0xFF9BE9A8),  // 1–9
        if (isDark) Color(0xFF006D32) else Color(0xFF40C463),  // 10–29
        if (isDark) Color(0xFF26A641) else Color(0xFF30A14E),  // 30–59
        baseColor                                     // 60+
    )

    fun bucket(pages: Int): Int = when {
        pages <= 0   -> 0
        pages < 10   -> 1
        pages < 30   -> 2
        pages < 60   -> 3
        else         -> 4
    }

    val scrollState = rememberScrollState()

    Column(modifier = modifier) {
        Row {
            // Sticky day-of-week labels on the left
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .padding(top = 20.dp),      // align with first row of cells
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val labels = listOf("S", "M", "T", "W", "T", "F", "S")
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        modifier = Modifier.height(10.dp)
                    )
                }
            }

            // Scrollable grid
            Column(modifier = Modifier.horizontalScroll(scrollState)) {

                // Grid canvas — fixed pixel width = totalWeeks * (cell + gap)
                Canvas(
                    modifier = Modifier
                        .width((totalWeeks * 12).dp)   // 12dp per cell column
                        .height(84.dp)
                ) {
                    val cell = 10.dp.toPx()
                    val gap  = 2.dp.toPx()

                    for (w in 0 until totalWeeks) {
                        for (d in 0 until 7) {
                            val index = w * 7 + d
                            if (index >= totalDays) continue
                            val date = startOfWindow.plusDays(index.toLong())
                            if (date.isAfter(today)) continue

                            val pages = byDay[date.toString()]?.pages ?: 0
                            val color = levelColors[bucket(pages)]
                            val topLeft = Offset(w * (cell + gap), d * (cell + gap))

                            drawRoundRect(
                                color = color,
                                topLeft = topLeft,
                                size = Size(cell, cell),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )

                            if (date == today) {
                                drawRoundRect(
                                    color = todayBorder,
                                    topLeft = topLeft,
                                    size = Size(cell, cell),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = labelColor)
            Spacer(Modifier.width(4.dp))
            levelColors.forEach { c ->
                Canvas(Modifier.size(10.dp)) {
                    drawRoundRect(
                        color = c,
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text("More", style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
    }
}