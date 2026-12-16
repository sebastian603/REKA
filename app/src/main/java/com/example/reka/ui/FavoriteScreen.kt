package com.example.reka.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reka.data.TestItem
import com.example.reka.data.categoryOptions

/**
 * Layar Daftar Favorit.
 * Input : filter kategori, ketuk bintang (lepas favorit), ubah kategori kartu.
 * Output: daftar jurnal favorit (LazyColumn) dari API, atau dari SQLite saat offline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteScreen(
    onBack: () -> Unit,
    viewModel: FavoriteViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editing by rememberSaveable(stateSaver = TestItemSaver) { mutableStateOf<TestItem?>(null) }  // jurnal yang kategorinya diubah

    // Tampilkan pesan singkat (misalnya gagal mengubah) sebagai snackbar
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    MaterialTheme(colorScheme = RekaColors) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Jurnal Favorit", fontSize = 24.sp)
                            if (!state.isLoading && state.error == null) {
                                Text(
                                    text = "${state.visible.size} jurnal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Filter kategori
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text("Semua") }
                    )
                    state.categories.forEach { item ->
                        FilterChip(
                            selected = state.selectedCategory == item,
                            onClick = { viewModel.selectCategory(item) },
                            label = { Text(item) }
                        )
                    }
                }

                if (state.fromCache) {
                    Text(
                        text = "Mode offline: menampilkan data tersimpan",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        state.isLoading -> CircularProgressIndicator()

                        state.error != null -> Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(state.error ?: "")
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { viewModel.load() }) { Text("Retry") }
                        }

                        state.visible.isEmpty() -> Text(
                            "Belum ada jurnal favorit",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        else -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(state.visible, key = { it.id }) { journal ->
                                JournalCard(
                                    journal = journal,
                                    onFavoriteClick = { viewModel.removeFavorite(journal) },
                                    onCategoryClick = {
                                        viewModel.clearSheetError()
                                        editing = journal
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sheet untuk mengubah kategori (bisa memilih atau mengetik kategori baru)
        editing?.let { journal ->
            CategorySheet(
                heading = "Ubah kategori",
                title = journal.title,
                initialCategory = journal.category,
                options = categoryOptions(state.categories),
                confirmLabel = "Simpan kategori",
                isSaving = state.isSaving,
                errorMessage = state.sheetError,
                onConfirm = { category ->
                    viewModel.changeCategory(journal, category) { editing = null }
                },
                onDismiss = { editing = null }
            )
        }
    }
}
