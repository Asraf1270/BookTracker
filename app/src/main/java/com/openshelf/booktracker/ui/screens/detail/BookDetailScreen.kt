package com.openshelf.booktracker.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openshelf.booktracker.BookTrackerApp
import com.openshelf.booktracker.data.local.entity.BookEntity
import com.openshelf.booktracker.data.local.entity.BookNoteEntity
import com.openshelf.booktracker.data.local.entity.NoteType
import com.openshelf.booktracker.data.local.entity.ReadingSessionEntity
import com.openshelf.booktracker.data.local.entity.ReadingStatus
import com.openshelf.booktracker.ui.components.BookCover
import com.openshelf.booktracker.ui.components.EmptyStateView
import com.openshelf.booktracker.ui.components.InlinePill
import com.openshelf.booktracker.ui.components.PremiumSegmentedControl
import com.openshelf.booktracker.ui.components.ProgressRing
import com.openshelf.booktracker.ui.components.RatingStars
import com.openshelf.booktracker.ui.components.SectionHeader
import com.openshelf.booktracker.ui.components.SoftCard
import com.openshelf.booktracker.ui.screens.library.AddEditBookSheet
import com.openshelf.booktracker.ui.theme.GoldDark
import com.openshelf.booktracker.ui.theme.GoldLight
import com.openshelf.booktracker.ui.theme.bookGradient
import com.openshelf.booktracker.util.ViewModelFactory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class NotesFilter { ALL, NOTES, QUOTES }

@Composable
fun BookDetailScreen(
    bookId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as BookTrackerApp
    val factory = remember { ViewModelFactory(app) }
    val vm: BookDetailViewModel = viewModel(factory = factory)

    val book by vm.book.collectAsStateWithLifecycle()
    val notesState by vm.notesState.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()

    var showProgressDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<BookNoteEntity?>(null) }
    var pendingDeleteNote by remember { mutableStateOf<BookNoteEntity?>(null) }
    var pendingDeleteBook by remember { mutableStateOf(false) }
    var notesFilter by remember { mutableStateOf(NotesFilter.ALL) }
    var showEditSheet by remember { mutableStateOf(false) }
    val current = book

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (current != null) {
                FloatingActionButton(
                    onClick = { showAddNoteDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add note")
                }
            }
        }
    ) { innerPadding ->
        if (current == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Book not found", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        val visibleNotes = when (notesFilter) {
            NotesFilter.ALL -> notesState.notes + notesState.quotes
            NotesFilter.NOTES -> notesState.notes
            NotesFilter.QUOTES -> notesState.quotes
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = innerPadding.calculateBottomPadding() + 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DetailHero(
                    book = current,
                    onBack = onBack,
                    onEdit = { showEditSheet = true },
                    onDelete = { pendingDeleteBook = true },
                    onEditRating = { showRatingDialog = true }
                )
            }

            item {
                ProgressCard(book = current) { showProgressDialog = true }
            }

            item {
                ActionsRow(
                    onQuickAdd = { delta ->
                        vm.updatePage((current.currentPage + delta).coerceAtMost(current.totalPages))
                    },
                    onCustom = { showProgressDialog = true },
                    onTimer = { showTimerDialog = true }
                )
            }

            if (sessions.isNotEmpty()) {
                item {
                    SessionsCard(sessions = sessions)
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Marginalia",
                        subtitle = "Your notes & quotes",
                        leadingIcon = Icons.Filled.Edit
                    )
                    PremiumSegmentedControl(
                        options = NotesFilter.values().toList(),
                        selected = notesFilter,
                        label = { f ->
                            when (f) {
                                NotesFilter.ALL -> "All (${notesState.notes.size + notesState.quotes.size})"
                                NotesFilter.NOTES -> "Notes (${notesState.notes.size})"
                                NotesFilter.QUOTES -> "Quotes (${notesState.quotes.size})"
                            }
                        },
                        onSelect = { notesFilter = it }
                    )
                }
            }

            if (visibleNotes.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.Edit,
                        title = "No ${if (notesFilter == NotesFilter.QUOTES) "quotes" else "notes"} yet",
                        message = "Tap + to add one."
                    )
                }
            } else {
                items(visibleNotes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onEdit = { editingNote = note },
                        onDelete = { pendingDeleteNote = note }
                    )
                }
            }
        }
    }

    // ---------------- Dialogs ----------------

    if (showProgressDialog && current != null) {
        PageProgressDialog(
            book = current,
            onDismiss = { showProgressDialog = false },
            onConfirm = { page -> vm.updatePage(page); showProgressDialog = false }
        )
    }

    if (showTimerDialog && current != null) {
        ReadingTimerDialog(
            bookId = current.id,
            initialPage = current.currentPage,
            totalPages = current.totalPages,
            onDismiss = { showTimerDialog = false },
            onFinish = { result ->
                vm.logSession(
                    startedAt = result.startedAt,
                    endedAt = result.endedAt,
                    startPage = result.startPage,
                    endPage = result.endPage
                )
                showTimerDialog = false
            }
        )
    }

    if (showRatingDialog && current != null) {
        RatingDialog(
            initial = current.rating,
            onDismiss = { showRatingDialog = false },
            onSave = { newRating ->
                vm.updateRating(newRating)
                showRatingDialog = false
            }
        )
    }

    if (showAddNoteDialog) {
        NoteEditorDialog(
            initial = null,
            totalPages = current?.totalPages ?: 0,
            onDismiss = { showAddNoteDialog = false },
            onSave = { type, content, page, tags ->
                vm.addNote(type, content, page, tags)
                showAddNoteDialog = false
            }
        )
    }

    editingNote?.let { note ->
        NoteEditorDialog(
            initial = note,
            totalPages = current?.totalPages ?: 0,
            onDismiss = { editingNote = null },
            onSave = { type, content, page, tags ->
                vm.updateNote(
                    note.copy(type = type, content = content, pageNumber = page, tags = tags)
                )
                editingNote = null
            }
        )
    }

    pendingDeleteNote?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            title = { Text("Delete note?") },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteNote(note); pendingDeleteNote = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingDeleteBook) {
        AlertDialog(
            onDismissRequest = { pendingDeleteBook = false },
            title = { Text("Delete book?") },
            text = { Text("Deletes the book, its sessions, and its notes.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteBook { pendingDeleteBook = false; onBack() }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBook = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditSheet && current != null) {
        AddEditBookSheet(
            existingBook = current,
            onDismiss = { showEditSheet = false },
            onSave = {
                vm.updateBook(it)
                showEditSheet = false
            }
        )
    }
}

// ---------------- Sub-composables ----------------

@Composable
private fun DetailHero(
    book: BookEntity,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEditRating: () -> Unit
) {
    val coverColor = Color(book.coverColor)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ratingGold = if (isDark) GoldDark else GoldLight

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bookGradient(book.coverColor))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onEdit,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit book",
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Surface(
                        onClick = onDelete,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete book",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                BookCover(
                    coverColor = book.coverColor,
                    coverImageUri = book.coverImageUri,
                    title = book.title,
                    modifier = Modifier.size(width = 104.dp, height = 152.dp),
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        fontFamily = FontFamily.Serif,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = book.author,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InlinePill(
                            text = book.status.pretty(),
                            tint = coverColor
                        )
                        if (!book.genre.isNullOrBlank()) {
                            InlinePill(
                                text = book.genre,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEditRating)
                            .padding(vertical = 4.dp)
                    ) {
                        RatingStars(
                            rating = book.rating,
                            starSize = 20.dp,
                            filledColor = ratingGold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (book.rating <= 0f) "Tap to rate" else "%.1f".format(book.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ProgressCard(book: BookEntity, onEdit: () -> Unit) {
    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressRing(
                progress = book.progressFraction,
                size = 68.dp,
                strokeWidth = 7.dp
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${book.currentPage} / ${book.totalPages} pages",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${book.progressPercent}% complete",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { book.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(book.coverColor)
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit progress")
            }
        }
    }
}

@Composable
private fun ActionsRow(
    onQuickAdd: (Int) -> Unit,
    onCustom: () -> Unit,
    onTimer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(5, 10, 20).forEach { delta ->
                FilledTonalButton(
                    onClick = { onQuickAdd(delta) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("+$delta")
                }
            }
            FilledTonalButton(
                onClick = onCustom,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Text("Custom")
            }
        }
        Button(
            onClick = onTimer,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Start Reading Timer")
        }
    }
}

@Composable
private fun SessionsCard(sessions: List<ReadingSessionEntity>) {
    val totalMin = sessions.sumOf { it.durationSeconds } / 60
    val totalPages = sessions.sumOf { it.pagesRead }

    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        SectionHeader(
            title = "Reading Sessions",
            subtitle = "${sessions.size} sessions · $totalPages pages · $totalMin min",
            leadingIcon = Icons.Outlined.Schedule
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(6.dp))
        sessions.take(5).forEach { session ->
            SessionRow(session = session)
        }
        if (sessions.size > 5) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "+ ${sessions.size - 5} more",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SessionRow(session: ReadingSessionEntity) {
    val date = Instant.ofEpochMilli(session.startedAt)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
    val minutes = session.durationSeconds / 60
    val label = when {
        minutes >= 60 -> "${minutes / 60}h ${minutes % 60}m"
        minutes > 0 -> "${minutes}m"
        else -> "${session.durationSeconds}s"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = date.format(DateTimeFormatter.ofPattern("MMM d")),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "pp. ${session.startPage} → ${session.endPage} (+${session.pagesRead})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun NoteCard(
    note: BookNoteEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SoftCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        onClick = onEdit
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InlinePill(
                text = if (note.type == NoteType.QUOTE) "Quote" else "Note",
                tint = if (note.type == NoteType.QUOTE) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
            if (note.pageNumber != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "p.${note.pageNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Delete",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = note.content,
            fontFamily = if (note.type == NoteType.QUOTE) FontFamily.Serif else FontFamily.Default,
            style = if (note.type == NoteType.QUOTE) {
                MaterialTheme.typography.bodyLarge
            } else {
                MaterialTheme.typography.bodyMedium
            }
        )
        if (note.tags.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = note.tags.joinToString(" · ") { "#$it" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PageProgressDialog(
    book: BookEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var pageInput by remember { mutableStateOf(book.currentPage.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update page") },
        text = {
            OutlinedTextField(
                value = pageInput,
                onValueChange = { pageInput = it.filter(Char::isDigit) },
                label = { Text("Current page (of ${book.totalPages})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    pageInput.toIntOrNull()?.let { onConfirm(it.coerceIn(0, book.totalPages)) }
                },
                enabled = pageInput.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RatingDialog(
    initial: Float,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit
) {
    var rating by remember { mutableFloatStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate this book") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (rating <= 0f) "Not rated" else "%.1f / 5".format(rating),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = rating,
                    onValueChange = { rating = it },
                    valueRange = 0f..5f,
                    steps = 9
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(rating) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NoteEditorDialog(
    initial: BookNoteEntity?,
    totalPages: Int,
    onDismiss: () -> Unit,
    onSave: (NoteType, String, Int?, List<String>) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: NoteType.NOTE) }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var pageInput by remember { mutableStateOf(initial?.pageNumber?.toString() ?: "") }
    var tagsInput by remember { mutableStateOf(initial?.tags?.joinToString(",") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Note or Quote" else "Edit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PremiumSegmentedControl(
                    options = listOf(NoteType.NOTE, NoteType.QUOTE),
                    selected = type,
                    label = { if (it == NoteType.NOTE) "Note" else "Quote" },
                    onSelect = { type = it }
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (type == NoteType.QUOTE) "Quote text" else "Note text") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter(Char::isDigit) },
                    label = { Text("Page (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Tags (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val page = pageInput.toIntOrNull()?.takeIf { it in 1..totalPages }
                    val tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(type, content, page, tags)
                },
                enabled = content.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun ReadingStatus.pretty(): String = when (this) {
    ReadingStatus.WANT_TO_READ -> "Want to Read"
    ReadingStatus.CURRENTLY_READING -> "Reading"
    ReadingStatus.COMPLETED -> "Completed"
}
