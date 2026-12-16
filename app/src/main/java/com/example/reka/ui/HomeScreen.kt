package com.example.reka.ui

// Layout tools: Column = vertical, Row = horizontal, Box = stacked (like div + flexbox)
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
// Material 3 = ready-made components (like a UI library such as shadcn)
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
// State and effects (like React hooks)
import androidx.compose.runtime.saveable.listSaver
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
// Our own files
import com.example.reka.R
import com.example.reka.data.ApiClient
import com.example.reka.data.NewJournal
import com.example.reka.data.JournalRepository
import com.example.reka.data.TestItem
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.example.reka.data.categoryOptions
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * App colors, similar to CSS variables.
 * Format is 0xFF followed by a hex color, so #18181B becomes 0xFF18181B.
 *
 * "on..." means the color of content drawn on top of something.
 * Example: onBackground is the text color used on the background.
 */
internal val RekaColors = darkColorScheme(
    primary = Color(0xFFD4D4D8),          // buttons and loading spinner
    onPrimary = Color(0xFF18181B),        // text inside buttons
    background = Color(0xFF18181B),       // screen background (darkest gray)
    onBackground = Color(0xFFF4F4F5),     // main text
    surface = Color(0xFF18181B),          // top bar background
    onSurface = Color(0xFFF4F4F5),        // top bar and card title text
    surfaceVariant = Color(0xFF232326),   // card background (lighter gray)
    onSurfaceVariant = Color(0xFFA1A1AA)  // secondary text
)

// Yellow used for the favorite bookmark
private val BookmarkColor = Color(0xFFFACC15)

// Thin line around each card
private val CardBorderColor = Color(0xFF34343A)

// Add button settings
private val FabColor = Color(0xFF3F3F46)
private val FabBorderColor = Color(0xFF52525B)
private val PlusColor = Color(0xFFF4F4F5)

// Soft red for the delete icon
private val DeleteColor = Color(0xFFF87171)
private val FabSize = 72.dp          // diameter
private val FabBottomSpace = 64.dp   // extra gap below, reserved for the nav bar

// A ribbon with a V-shaped notch at the bottom.
// We connect points like drawing an SVG path. (0, 0) is the top-left corner.
private val BookmarkShape = GenericShape { size, _ ->
    moveTo(0f, 0f)                               // top left
    lineTo(size.width, 0f)                       // top right
    lineTo(size.width, size.height)              // bottom right
    lineTo(size.width / 2f, size.height * 0.7f)  // middle notch
    lineTo(0f, size.height)                      // bottom left
    close()                                      // back to the start
}

/** Permintaan membuka sheet kategori: untuk menambah favorit, atau hanya mengubah kategori */
private data class CategorySheetRequest(val journal: TestItem, val asFavorite: Boolean)

/** Menyimpan sheet kategori yang sedang terbuka supaya tidak hilang saat rotasi */
private val CategorySheetSaver = listSaver<CategorySheetRequest?, Any>(
    save = { request ->
        if (request == null) emptyList()
        else listOf(Json.encodeToString(request.journal), request.asFavorite)
    },
    restore = { CategorySheetRequest(Json.decodeFromString(it[0] as String), it[1] as Boolean) }
)

/**
 * The home page. It holds the state and fetches the data.
 *
 * @Composable marks a function that draws UI, like a React component.
 */
@Composable
fun HomeScreen(onOpenFavorites: () -> Unit = {}) {
    // State: when a value changes, the UI that reads it redraws.
    // React: const [journals, setJournals] = useState([])
    // "remember" keeps the value between redraws.
    var journals by remember { mutableStateOf<List<TestItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }  // null = no error

    // Increasing this number triggers a new fetch (used by Retry)
    var reloadCount by remember { mutableIntStateOf(0) }

    // Teks yang sedang diketik di kolom pencarian
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // Needed to run suspend functions from a click
    val scope = rememberCoroutineScope()

    // Repository dipakai untuk operasi favorit dan kategori (API + cache SQLite)
    val context = LocalContext.current
    val repository = remember { JournalRepository(context) }

    // State for the "New journal" sheet
    var showForm by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by rememberSaveable { mutableStateOf<String?>(null) }
    var formJournal by rememberSaveable(stateSaver = TestItemSaver) { mutableStateOf<TestItem?>(null) }  // null = tulis baru, isi = edit

    // Pesan singkat (snackbar) dan sheet kategori untuk fitur favorit
    var message by remember { mutableStateOf<String?>(null) }
    var sheetRequest by rememberSaveable(stateSaver = CategorySheetSaver) { mutableStateOf<CategorySheetRequest?>(null) }
    var isSheetSaving by remember { mutableStateOf(false) }
    var sheetError by rememberSaveable { mutableStateOf<String?>(null) }

    // React: useEffect(() => { ... }, [reloadCount])
    LaunchedEffect(reloadCount) {
        isLoading = true
        error = null
        try {
            // Calls Supabase. It waits here without freezing the screen (like await).
            journals = ApiClient.api.getTestItems()
        } catch (e: CancellationException) {
            // The screen cancelled this task. This is normal, so pass it on.
            throw e
        } catch (e: Exception) {
            // A real error, such as no internet
            error = e.message ?: "Something went wrong"  // ?: works like ??
        }
        isLoading = false
    }

    // Pass the data down, like props
    HomeContent(
        journals = journals,
        isLoading = isLoading,
        error = error,
        onRetry = { reloadCount++ },
        searchQuery = searchQuery,
        onSearchChange = { searchQuery = it },
        onOpenFavorites = onOpenFavorites,
        message = message,
        onMessageShown = { message = null },
        onFavoriteClick = { journal ->
            if (journal.favorite) {
                // Sudah favorit: ketuk lagi untuk melepas favorit
                scope.launch {
                    try {
                        val updated = repository.setFavorite(journal.id, false)
                        journals = journals.map { if (it.id == journal.id) updated else it }
                        message = "Dihapus dari favorit"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = e.message ?: "Gagal melepas favorit"
                    }
                }
            } else {
                // Belum favorit: pilih kategori dulu, lalu simpan sebagai favorit
                sheetError = null
                sheetRequest = CategorySheetRequest(journal, asFavorite = true)
            }
        },
        onCategoryClick = { journal ->
            sheetError = null
            sheetRequest = CategorySheetRequest(journal, asFavorite = false)
        },
        onAddClick = {
            saveError = null  // forget any old error
            formJournal = null  // mode tulis jurnal baru
            showForm = true
        },
        onEditClick = { journal ->
            saveError = null
            formJournal = journal  // mode edit
            showForm = true
        },
        onDeleteClick = { journal ->
            scope.launch {
                try {
                    val deleted = ApiClient.api.deleteJournal("eq.${journal.id}")
                    if (deleted.isEmpty()) {
                        error = "Nothing was deleted. Check the delete policy."
                    } else {
                        // Remove the card without reloading, like .filter() in React
                        journals = journals.filter { it.id != journal.id }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: "Failed to delete journal"
                }
            }
        }
    )

    // Like {showForm && <AddJournalSheet />}
    if (showForm) {
        val editing = formJournal  // null = jurnal baru, isi = jurnal yang sedang diedit
        MaterialTheme(colorScheme = RekaColors) {  // same dark colors as the page
            AddJournalSheet(
                isSaving = isSaving,
                errorMessage = saveError,
                onDismiss = { showForm = false },
                categories = categoryOptions(journals.map { it.category }),
                initial = editing,
                onSubmit = { form ->
                    isSaving = true  // disables the button to prevent double taps
                    saveError = null
                    scope.launch {
                        try {
                            // 1. Unggah foto baru (kalau ada) ke Supabase Storage
                            val uploadedUrl = form.imageUri?.let { repository.uploadImage(it) }

                            if (editing == null) {
                                // 2a. Tulis jurnal baru
                                ApiClient.api.createJournal(
                                    NewJournal(
                                        userId = 1,  // fixed until we add login
                                        title = form.title,
                                        description = form.description.ifBlank { null },
                                        favorite = form.favorite,
                                        category = form.category,
                                        imageUrl = uploadedUrl,
                                        createdAt = currentTimestamp()
                                    )
                                )
                                reloadCount++  // fetch the list again
                            } else {
                                // 2b. Simpan perubahan pada jurnal yang diedit
                                val imageUrl = when {
                                    uploadedUrl != null -> uploadedUrl  // foto diganti
                                    form.removeImage -> null            // foto dihapus
                                    else -> editing.imageUrl            // foto tetap
                                }
                                val updated = repository.updateJournal(
                                    id = editing.id,
                                    title = form.title,
                                    description = form.description.ifBlank { null },
                                    favorite = form.favorite,
                                    category = form.category,
                                    imageUrl = imageUrl
                                )
                                journals = journals.map { if (it.id == updated.id) updated else it }
                                message = "Perubahan disimpan"
                            }
                            showForm = false  // close the sheet
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            saveError = e.message ?: "Failed to save journal"
                        } finally {
                            isSaving = false  // runs on success and failure
                        }
                    }
                }
            )
        }
    }

    // Sheet kategori: dipakai untuk "Tambah ke favorit" dan "Ubah kategori"
    sheetRequest?.let { request ->
        MaterialTheme(colorScheme = RekaColors) {
            CategorySheet(
                heading = if (request.asFavorite) "Tambah ke favorit" else "Ubah kategori",
                title = request.journal.title,
                initialCategory = request.journal.category,
                options = categoryOptions(journals.map { it.category }),
                confirmLabel = if (request.asFavorite) "Simpan ke favorit" else "Simpan kategori",
                isSaving = isSheetSaving,
                errorMessage = sheetError,
                onConfirm = { category ->
                    isSheetSaving = true
                    sheetError = null
                    scope.launch {
                        try {
                            val updated = if (request.asFavorite) {
                                repository.setFavorite(request.journal.id, true, category)
                            } else {
                                repository.setCategory(request.journal.id, category)
                            }
                            journals = journals.map { if (it.id == updated.id) updated else it }
                            message = if (request.asFavorite) {
                                "Masuk favorit di kategori ${updated.category}"
                            } else {
                                "Kategori diubah ke ${updated.category}"
                            }
                            sheetRequest = null
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            sheetError = e.message ?: "Gagal menyimpan"
                        } finally {
                            isSheetSaving = false
                        }
                    }
                },
                onDismiss = { sheetRequest = null }
            )
        }
    }
}

/**
 * Draws the page using only what it receives. It fetches nothing,
 * which lets the preview at the bottom show it with fake data.
 *
 * @param journals list of journals to show
 * @param isLoading true while data is being fetched
 * @param error error message, or null if there is none
 * @param onRetry runs when the Retry button is pressed
 * @param onAddClick runs when the + button is pressed
 * @param onDeleteClick runs when a card's trash icon is pressed
 */
@OptIn(ExperimentalMaterial3Api::class)  // TopAppBar is still marked experimental
@Composable
private fun HomeContent(
    journals: List<TestItem>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,  // a function with no arguments, like () => void
    onAddClick: () -> Unit,
    onDeleteClick: (TestItem) -> Unit,  // receives the journal that was clicked
    onFavoriteClick: (TestItem) -> Unit = {},
    onCategoryClick: (TestItem) -> Unit = {},
    onEditClick: (TestItem) -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    searchQuery: String = "",
    onSearchChange: (String) -> Unit = {},
    message: String? = null,
    onMessageShown: () -> Unit = {}
) {
    // Daftar jurnal setelah disaring oleh teks pencarian
    val visibleJournals = remember(journals, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            journals  // kolom kosong: tampilkan semua
        } else {
            journals.filter {
                it.title.contains(q, ignoreCase = true) ||
                        (it.description ?: "").contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
            }
        }
    }

    // Pesan singkat di bawah layar (misalnya "Dihapus dari favorit")
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    // Applies our colors to everything inside
    MaterialTheme(colorScheme = RekaColors) {
        // Scaffold is the page skeleton: top bar plus content
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("My Journals", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            // Entry count, shown once the data has loaded
                            if (!isLoading && error == null) {
                                Text(
                                    text = if (journals.size == 1) "1 entry" else "${journals.size} entries",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onOpenFavorites) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Buka favorit",
                                tint = BookmarkColor
                            )
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            // Stays fixed at the bottom right while the list scrolls
            floatingActionButton = { AddButton(onClick = onAddClick) }
        ) { innerPadding ->
            Box(
                // Modifier = styling, similar to className
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),  // keeps content below the top bar
                contentAlignment = Alignment.Center
            ) {
                // "when" is like switch. Only the first matching branch is shown.
                when {
                    // 1. Loading
                    isLoading -> CircularProgressIndicator()

                    // 2. Error
                    error != null -> Column(
                        modifier = Modifier.padding(24.dp),  // dp = screen-independent pixels
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(error)
                        Spacer(Modifier.height(16.dp))  // empty gap
                        Button(onClick = onRetry) { Text("Retry") }
                    }

                    // 3. Nothing to show
                    journals.isEmpty() -> Text(
                        "No journals yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 4. The list. LazyColumn only builds the items near the screen.
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        // Space around the list. The big bottom value lets the
                        // last card scroll above the + button.
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            top = 8.dp,
                            end = 20.dp,
                            bottom = FabSize + FabBottomSpace + 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)  // gap between cards
                    ) {
                        // Newest first, then split into "Today", "Yesterday", "Earlier"
                        // Kolom pencarian sebagai item pertama di daftar
                        item(key = "search") {
                            SearchField(query = searchQuery, onQueryChange = onSearchChange)
                        }

                        // Tidak ada jurnal yang cocok dengan teks pencarian
                        if (visibleJournals.isEmpty()) {
                            item(key = "no-results") {
                                Text(
                                    text = "Tidak ada hasil untuk \"$searchQuery\"",
                                    modifier = Modifier.padding(top = 16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val sections = visibleJournals
                            .sortedByDescending { parseDate(it.createdAt)?.time ?: 0L }
                            .groupBy { sectionLabel(parseDate(it.createdAt)) }

                        sections.forEach { (label, journalsInSection) ->
                            // One header per section. Empty sections don't appear.
                            item(key = "header-$label") { SectionHeader(label) }

                            // Like .map(), and "key" is like React's key prop
                            items(journalsInSection, key = { it.id }) { journal ->
                                JournalCard(
                                    journal = journal,
                                    onDeleteClick = { onDeleteClick(journal) },
                                    onEditClick = { onEditClick(journal) },
                                    onFavoriteClick = { onFavoriteClick(journal) },
                                    onCategoryClick = { onCategoryClick(journal) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Kolom ketik untuk mencari jurnal, dengan tombol silang untuk menghapus teks */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Cari judul, isi, atau kategori") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            // Tombol silang hanya muncul kalau ada teks
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp)
    )
}

/** Small title with a thin line, above a group of cards */
@Composable
private fun SectionHeader(label: String) {
    Row(
        modifier = Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // The line fills the rest of the row
        HorizontalDivider(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            color = CardBorderColor
        )
    }
}

/**
 * One journal card, from top to bottom: title, description, then date and delete.
 * Favorites have a bookmark hanging from the top edge.
 *
 * @param journal the journal to display
 * @param onDeleteClick runs when the trash icon is pressed
 */
@Composable
internal fun JournalCard(
    journal: TestItem,
    onDeleteClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    onFavoriteClick: () -> Unit = {},
    onCategoryClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),  // like border-radius
        border = BorderStroke(1.dp, CardBorderColor),  // like border: 1px solid
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        // Box stacks things, so the bookmark can sit on top (like position: absolute)
        Box {
            Column {
                // Gambar dari internet (hanya jika ada URL)
                if (!journal.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = journal.imageUrl,
                        contentDescription = journal.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                }

                // Text area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 18.dp)
                ) {
                    Text(
                        text = journal.title,
                        // extra space on the right so text doesn't touch the bookmark
                        modifier = Modifier.padding(end = if (journal.favorite) 36.dp else 0.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis  // adds "..." if too long
                    )

                    // Show the description only if it has text
                    if (!journal.description.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = journal.description,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,  // roomier lines
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = CardBorderColor)

                // Footer: tanggal + hapus, lalu chip kategori dan favorit
                Column(
                    modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatDate(parseDate(journal.createdAt)),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (onEditClick != null) {
                            IconButton(onClick = onEditClick) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit journal",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (onDeleteClick != null) {
                            IconButton(onClick = onDeleteClick) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_trash),
                                    contentDescription = "Delete journal",
                                    modifier = Modifier.size(20.dp),
                                    tint = DeleteColor
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Chip kategori: ketuk untuk mengubah / mengetik kategori baru
                        AssistChip(
                            onClick = { onCategoryClick?.invoke() },
                            label = {
                                Text(
                                    text = journal.category + if (onCategoryClick != null) " \u25BE" else "",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.widthIn(max = 200.dp)
                        )
                        // Chip favorit: ketuk untuk menambah / melepas favorit
                        AssistChip(
                            onClick = onFavoriteClick,
                            label = { Text(if (journal.favorite) "Favorit" else "Tambah favorit") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (journal.favorite) Icons.Filled.Star else Icons.Outlined.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                labelColor = if (journal.favorite) BookmarkColor
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingIconContentColor = if (journal.favorite) BookmarkColor
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            if (journal.favorite) {
                // Pita kuning juga bisa diketuk untuk melepas favorit
                Box(
                    Modifier
                        .align(Alignment.TopEnd)  // top right corner
                        .clickable(onClick = onFavoriteClick)
                        .padding(start = 12.dp, end = 22.dp, bottom = 12.dp)
                ) {
                    Box(
                        Modifier
                            .size(width = 18.dp, height = 30.dp)
                            .background(BookmarkColor, BookmarkShape)
                    )
                }
            }
        }
    }
}

/**
 * Round button with a plus sign.
 *
 * @param onClick runs when the button is pressed
 */
@Composable
private fun AddButton(onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        modifier = Modifier
            .padding(bottom = FabBottomSpace)  // lifts the button up
            .size(FabSize)
            .border(1.dp, FabBorderColor, CircleShape)
            // label read aloud by screen readers
            .semantics { contentDescription = "Add journal" },
        shape = CircleShape,
        containerColor = FabColor
    ) {
        // The plus is two thin bars crossed in the center
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 24.dp, height = 3.dp).background(PlusColor))
            Box(Modifier.size(width = 3.dp, height = 24.dp).background(PlusColor))
        }
    }
}

/**
 * Preview with fake data. Open the "Split" or "Design" view in
 * Android Studio to see it without running the emulator.
 */
@Preview
@Composable
private fun HomePreview() {
    HomeContent(
        journals = listOf(
            TestItem(
                id = 1,
                userId = 1,
                title = "First day",
                description = "Started building Reka today.",
                favorite = true,
                createdAt = "2026-12-01T09:00:00+00:00"
            ),
            TestItem(
                id = 2,
                userId = 1,
                title = "API connected",
                description = "Supabase and Retrofit are finally working.",
                createdAt = "2026-11-20T09:00:00+00:00"
            )
        ),
        isLoading = false,
        error = null,
        onRetry = {},  // does nothing in the preview
        onAddClick = {},
        onDeleteClick = {}
    )
}