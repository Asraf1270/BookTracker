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
import com.openshelf.booktracker.util.ViewModelFactory