package com.openshelf.booktracker.ui.screens.library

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openshelf.booktracker.BookTrackerApp
import com.openshelf.booktracker.data.local.entity.BookEntity
import com.openshelf.booktracker.data.local.entity.ReadingStatus
import com.openshelf.booktracker.ui.components.BookCard
import com.openshelf.booktracker.ui.components.EmptyStateView
import com.openshelf.booktracker.ui.components.PremiumSegmentedControl
import com.openshelf.booktracker.util.ViewModelFactory
@Composable
fun LibraryScreen(
    onBookClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val factory = remember {
        ViewModelFactory(context.applicationContext as BookTrackerApp)
    }
    val vm: LibraryViewModel = viewModel(factory = factory)
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val selectedStatus by vm.selectedStatus.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<BookEntity?>(null) }
    var quickProgressBook by remember { mutableStateOf<BookEntity?>(null) }
    var pendingDeleteBook by remember { mutableStateOf<BookEntity?>(null) }

    val statuses = remember { ReadingStatus.entries }
    val pagerState = rememberPagerState(
        initialPage = statuses.indexOf(selectedStatus).coerceAtLeast(0),
        pageCount = { statuses.size }
    )
    var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }

    // Sync tab selection -> pager animation
    LaunchedEffect(selectedStatus) {
        val targetIndex = statuses.indexOf(selectedStatus)
        if (targetIndex >= 0 && pagerState.currentPage != targetIndex) {
            programmaticTargetPage = targetIndex
            try {
                pagerState.animateScrollToPage(targetIndex)
            } finally {
                if (programmaticTargetPage == targetIndex) {
                    programmaticTargetPage = null
                }
            }
        }
    }

    // Sync user swipe -> selected status
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, isScrolling) ->
                if (programmaticTargetPage == null) {
                    vm.selectStatus(statuses[page])
                } else if (!isScrolling) {
                    programmaticTargetPage = null
                    vm.selectStatus(statuses[page])
                }
            }
    }

    val activeBooks = uiState.booksFor(selectedStatus)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            PremiumFab(onClick = { showAddSheet = true })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LibraryHeader(
                bookCount = activeBooks.size,
                searching = searchQuery.isNotBlank()
            )
            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = vm::setSearchQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                placeholder = { Text("Search by title, author, genre…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.setSearchQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                PremiumSegmentedControl(
                    options = statuses,
                    selected = selectedStatus,
                    label = { it.shortLabel() },
                    onSelect = vm::selectStatus
                )
            }
            Spacer(Modifier.height(16.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageStatus = statuses[page]
                val pageBooks = uiState.booksFor(pageStatus)

                if (pageBooks.isEmpty() && !uiState.isLoading) {
                    EmptyStateView(
                        icon = Icons.Outlined.MenuBook,
                        title = emptyTitle(pageStatus),
                        message = emptyMessage(pageStatus),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 104.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(pageBooks, key = { it.id }) { book ->
                            BookCard(
                                book = book,
                                onClick = {
                                    editingBook = null
                                    onBookClick(book.id)
                                },
                                onQuickAddPages = { quickProgressBook = book },
                                onEdit = { editingBook = book },
                                onMarkCompleted = {
                                    vm.updateStatus(book.id, ReadingStatus.COMPLETED)
                                },
                                onDelete = { pendingDeleteBook = book }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddEditBookSheet(
            existingBook = null,
            onDismiss = { showAddSheet = false },
            onSave = { vm.addBook(it); showAddSheet = false }
        )
    }

    editingBook?.let { book ->
        AddEditBookSheet(
            existingBook = book,
            onDismiss = { editingBook = null },
            onSave = { vm.updateBook(it); editingBook = null }
        )
    }

    quickProgressBook?.let { book ->
        QuickProgressDialog(
            book = book,
            onDismiss = { quickProgressBook = null },
            onConfirm = { newPage ->
                vm.updateProgress(book.id, newPage)
                quickProgressBook = null
            }
        )
    }

    pendingDeleteBook?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBook = null },
            title = { Text("Delete book?") },
            text = { Text("Deletes \"${book.title}\" along with its sessions and notes.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteBook(book)
                    pendingDeleteBook = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBook = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LibraryHeader(bookCount: Int, searching: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "My Library",
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (searching) {
                    "Searching the shelves…"
                } else {
                    when {
                        bookCount == 0 -> "An empty shelf, ready for stories"
                        bookCount == 1 -> "1 book on this shelf"
                        else -> "$bookCount books on this shelf"
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
private fun PremiumFab(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(14.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Add book",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun QuickProgressDialog(
    book: BookEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var pageInput by remember { mutableStateOf(book.currentPage.toString()) }
    val currentValue = pageInput.toIntOrNull() ?: book.currentPage

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update progress") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Currently ${book.currentPage} of ${book.totalPages} pages",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 20).forEach { delta ->
                        OutlinedButton(
                            onClick = {
                                val next = (currentValue + delta).coerceAtMost(book.totalPages)
                                pageInput = next.toString()
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Text("+$delta")
                        }
                    }
                }
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter(Char::isDigit) },
                    label = { Text("Set page (of ${book.totalPages})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val clamped = currentValue.coerceIn(0, book.totalPages)
                val pct = if (book.totalPages > 0) (clamped * 100) / book.totalPages else 0
                Text(
                    "Will set to $clamped / ${book.totalPages} ($pct%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val final = currentValue.coerceIn(0, book.totalPages)
                    onConfirm(final)
                },
                enabled = pageInput.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
private fun ReadingStatus.shortLabel(): String = when (this) {
    ReadingStatus.WANT_TO_READ -> "Want"
    ReadingStatus.CURRENTLY_READING -> "Reading"
    ReadingStatus.COMPLETED -> "Done"
}

private fun emptyTitle(status: ReadingStatus): String = when (status) {
    ReadingStatus.WANT_TO_READ -> "Nothing on the wish list"
    ReadingStatus.CURRENTLY_READING -> "No book in progress"
    ReadingStatus.COMPLETED -> "No finished books yet"
}

private fun emptyMessage(status: ReadingStatus): String = when (status) {
    ReadingStatus.WANT_TO_READ -> "Tap + to add a book you'd like to read."
    ReadingStatus.CURRENTLY_READING -> "Pick a book and start reading."
    ReadingStatus.COMPLETED -> "Finish a book to see it here."
}