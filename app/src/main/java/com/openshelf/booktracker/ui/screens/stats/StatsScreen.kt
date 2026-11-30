package com.openshelf.booktracker.ui.screens.stats

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openshelf.booktracker.BookTrackerApp
import com.openshelf.booktracker.data.repository.ReminderSettings
import com.openshelf.booktracker.ui.components.PremiumSegmentedControl
import com.openshelf.booktracker.ui.components.ProgressRing
import com.openshelf.booktracker.ui.components.SectionHeader
import com.openshelf.booktracker.ui.components.SoftCard
import com.openshelf.booktracker.ui.components.StreakHeatmap
import com.openshelf.booktracker.util.ViewModelFactory
@Composable
fun StatsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as BookTrackerApp
    val factory = remember { ViewModelFactory(app) }
    val vm: StatsViewModel = viewModel(factory = factory)

    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val reminderState by vm.reminderSettings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { vm.exportTo(context.contentResolver, it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.importFrom(context.contentResolver, it) }
    }

    var menuOpen by remember { mutableStateOf(false) }
    var showMessageDialog by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message) {
        if (message != null) {
            showMessageDialog = message
            vm.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StatsHeader(
                onMoreClick = { menuOpen = true },
                menuOpen = menuOpen,
                onDismissMenu = { menuOpen = false },
                onExport = {
                    menuOpen = false
                    exportLauncher.launch("booktracker-backup-${System.currentTimeMillis()}.json")
                },
                onImport = {
                    menuOpen = false
                    importLauncher.launch(arrayOf("application/json", "text/*"))
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                PremiumSegmentedControl(
                    options = listOf(0, 1),
                    selected = selectedTab,
                    label = { if (it == 0) "Overview" else "Goals" },
                    onSelect = { selectedTab = it }
                )
            }

            Spacer(Modifier.height(16.dp))

            when (selectedTab) {
                0 -> OverviewTab(uiState)
                1 -> GoalsTab(
                    uiState = uiState,
                    onSave = vm::saveGoals,
                    reminder = reminderState,
                    onSaveReminder = { enabled, h, m -> vm.setReminder(enabled, h, m) }
                )
            }
        }
    }

    showMessageDialog?.let { msg ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showMessageDialog = null },
            title = { Text("Notice") },
            text = { Text(msg) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showMessageDialog = null }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun StatsHeader(
    onMoreClick: () -> Unit,
    menuOpen: Boolean,
    onDismissMenu: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "Reading Insights",
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Habits, streaks & milestones",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
        Box {
            Surface(
                onClick = onMoreClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "More",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = onDismissMenu) {
                DropdownMenuItem(
                    text = { Text("Export backup…") },
                    onClick = onExport
                )
                DropdownMenuItem(
                    text = { Text("Import backup…") },
                    onClick = onImport
                )
            }
        }
    }
}
@Composable
private fun OverviewTab(uiState: StatsUiState) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StreakHero(streakDays = uiState.currentStreakDays)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = "Books finished",
                    value = uiState.completedCount.toString(),
                    icon = Icons.Filled.CheckCircle,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Total books",
                    value = uiState.totalBookCount.toString(),
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = "Pages read",
                    value = uiState.totalPagesRead.toString(),
                    icon = Icons.Filled.AutoStories,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Minutes read",
                    value = (uiState.totalDurationSeconds / 60).toString(),
                    icon = Icons.Filled.Timer,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val hasDailyGoal = uiState.goals.dailyPageGoal > 0 || uiState.goals.dailyMinuteGoal > 0
        if (hasDailyGoal) {
            item {
                DailyGoalsCard(
                    todayPages = uiState.todayPages,
                    todayMinutes = (uiState.todayDurationSeconds / 60).toInt(),
                    pageGoal = uiState.goals.dailyPageGoal,
                    minuteGoal = uiState.goals.dailyMinuteGoal
                )
            }
        }

        item {
            SoftCard {
                SectionHeader(
                    title = "Reading activity",
                    subtitle = "Last 12 months · pages per day",
                    leadingIcon = Icons.Filled.LocalFireDepartment,
                    iconTint = MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.height(14.dp))
                StreakHeatmap(days = uiState.readingDays)
            }
        }

        if (uiState.goals.yearlyBookGoal > 0) {
            item {
                YearlyGoalCard(
                    completed = uiState.completedCount,
                    goal = uiState.goals.yearlyBookGoal
                )
            }
        }

        if (uiState.recentBooks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Recently updated",
                    subtitle = "Your latest reads",
                    leadingIcon = Icons.Filled.AutoStories
                )
            }
            items(uiState.recentBooks.size) { idx ->
                val b = uiState.recentBooks[idx]
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${b.author} · ${b.progressPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { b.progressFraction },
                            modifier = Modifier
                                .width(64.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = androidx.compose.ui.graphics.Color(b.coverColor),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakHero(streakDays: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                val days = if (streakDays == 1) "day" else "days"
                Text(
                    "$streakDays $days",
                    fontFamily = FontFamily.Serif,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    if (streakDays > 0) "Keep the flame alive"
                    else "Start today's reading to begin",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    SoftCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            value,
            fontFamily = FontFamily.Serif,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DailyGoalsCard(
    todayPages: Int,
    todayMinutes: Int,
    pageGoal: Int,
    minuteGoal: Int
) {
    SoftCard {
        SectionHeader(
            title = "Today's progress",
            subtitle = "Versus your daily goals",
            leadingIcon = Icons.Filled.Timer
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pageGoal > 0) {
                GoalRing(current = todayPages, target = pageGoal, label = "Pages")
            }
            if (pageGoal > 0 && minuteGoal > 0) {
                Spacer(Modifier.width(36.dp))
            }
            if (minuteGoal > 0) {
                GoalRing(current = todayMinutes, target = minuteGoal, label = "Minutes")
            }
        }
    }
}

@Composable
private fun GoalRing(current: Int, target: Int, label: String) {
    val progress = if (target > 0) current.toFloat() / target else 0f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(80.dp),
            contentAlignment = Alignment.Center
        ) {
            ProgressRing(
                progress = progress.coerceIn(0f, 1f),
                size = 80.dp,
                strokeWidth = 8.dp,
                showLabel = false
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$current", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("/ $target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun YearlyGoalCard(completed: Int, goal: Int) {
    val progress = if (goal > 0) completed.toFloat() / goal else 0f
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = progress.coerceIn(0f, 1f), size = 96.dp, strokeWidth = 10.dp)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Yearly goal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "$completed / $goal books",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (completed >= goal) "Goal reached — beautifully done!"
                    else "${goal - completed} books to go",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
@Composable
private fun GoalsTab(
    uiState: StatsUiState,
    onSave: (Int, Int, Int) -> Unit,
    reminder: ReminderSettings,
    onSaveReminder: (Boolean, Int, Int) -> Unit
) {
    var yearly by remember(uiState.goals.yearlyBookGoal) {
        mutableStateOf(uiState.goals.yearlyBookGoal.toString())
    }
    var dailyPages by remember(uiState.goals.dailyPageGoal) {
        mutableStateOf(uiState.goals.dailyPageGoal.toString())
    }
    var dailyMinutes by remember(uiState.goals.dailyMinuteGoal) {
        mutableStateOf(uiState.goals.dailyMinuteGoal.toString())
    }

    var reminderEnabled by remember(reminder.enabled) { mutableStateOf(reminder.enabled) }
    var reminderHour by remember(reminder.hour) { mutableStateOf(reminder.hour) }
    var reminderMinute by remember(reminder.minute) { mutableStateOf(reminder.minute) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SoftCard {
            SectionHeader(
                title = "Reading goals",
                subtitle = "Set intentions, then exceed them",
                leadingIcon = Icons.Outlined.Flag
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = yearly,
                onValueChange = { yearly = it.filter(Char::isDigit) },
                label = { Text("Books per year") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = dailyPages,
                onValueChange = { dailyPages = it.filter(Char::isDigit) },
                label = { Text("Pages per day") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = dailyMinutes,
                onValueChange = { dailyMinutes = it.filter(Char::isDigit) },
                label = { Text("Minutes per day") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave(
                        yearly.toIntOrNull() ?: 0,
                        dailyPages.toIntOrNull() ?: 0,
                        dailyMinutes.toIntOrNull() ?: 0
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save goals") }
        }
SoftCard {
            SectionHeader(
                title = "Daily reminder",
                subtitle = "A gentle nudge for reading days",
                leadingIcon = Icons.Filled.Timer,
                iconTint = MaterialTheme.colorScheme.tertiary
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Remind me daily", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Only if you haven't read yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { checked ->
                        reminderEnabled = checked
                        onSaveReminder(checked, reminderHour, reminderMinute)
                    }
                )
            }

            if (reminderEnabled) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = reminderHour.toString().padStart(2, '0'),
                        onValueChange = {
                            it.filter(Char::isDigit).toIntOrNull()?.let { v ->
                                reminderHour = v.coerceIn(0, 23)
                            }
                        },
                        label = { Text("Hour") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reminderMinute.toString().padStart(2, '0'),
                        onValueChange = {
                            it.filter(Char::isDigit).toIntOrNull()?.let { v ->
                                reminderMinute = v.coerceIn(0, 59)
                            }
                        },
                        label = { Text("Minute") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        onSaveReminder(true, reminderHour, reminderMinute)
                    }) { Text("Set") }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Reminder will fire at %02d:%02d".format(reminderHour, reminderMinute),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}