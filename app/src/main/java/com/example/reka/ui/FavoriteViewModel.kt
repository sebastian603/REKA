package com.example.reka.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.reka.data.JournalRepository
import com.example.reka.data.TestItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Semua yang dibutuhkan layar Favorit untuk menggambar dirinya */
data class FavoriteUiState(
    val favorites: List<TestItem> = emptyList(),
    val selectedCategory: String? = null,   // null = semua kategori
    val isLoading: Boolean = true,
    val error: String? = null,              // error saat memuat (layar penuh)
    val message: String? = null,            // pesan singkat (snackbar)
    val fromCache: Boolean = false,         // true = data dari SQLite (offline)
    val isSaving: Boolean = false,          // true saat menyimpan kategori
    val sheetError: String? = null          // error di dalam sheet kategori
) {
    /** Kategori yang dipakai oleh jurnal favorit (untuk chip filter) */
    val categories: List<String>
        get() = favorites.map { it.category }.distinct()

    /** Daftar yang tampil setelah filter kategori */
    val visible: List<TestItem>
        get() = if (selectedCategory == null) favorites
        else favorites.filter { it.category == selectedCategory }
}

class FavoriteViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = JournalRepository(application)

    private val _state = MutableStateFlow(FavoriteUiState())
    val state: StateFlow<FavoriteUiState> = _state.asStateFlow()

    init {
        load()
    }

    /** Ganti daftar favorit. Filter dilepas kalau kategorinya sudah tidak ada lagi. */
    private fun FavoriteUiState.withFavorites(list: List<TestItem>) = copy(
        favorites = list,
        selectedCategory = selectedCategory?.takeIf { sel -> list.any { it.category == sel } }
    )

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val result = repository.loadFavorites()
                _state.update {
                    it.withFavorites(result.items).copy(fromCache = result.fromCache, isLoading = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Gagal memuat favorit") }
            }
        }
    }

    fun selectCategory(category: String?) {
        _state.update { it.copy(selectedCategory = category) }
    }

    /** Lepas favorit: PATCH favorite=false, lalu hapus dari daftar */
    fun removeFavorite(journal: TestItem) {
        viewModelScope.launch {
            try {
                repository.setFavorite(journal.id, false)
                _state.update { s ->
                    s.withFavorites(s.favorites.filter { it.id != journal.id })
                        .copy(message = "Dihapus dari favorit")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "Gagal melepas favorit") }
            }
        }
    }

    /** Ubah kategori: PATCH category, lalu perbarui item. onSuccess menutup sheet. */
    fun changeCategory(journal: TestItem, category: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, sheetError = null) }
            try {
                val updated = repository.setCategory(journal.id, category)
                _state.update { s ->
                    s.withFavorites(s.favorites.map { if (it.id == journal.id) updated else it })
                        .copy(isSaving = false, message = "Kategori diubah ke ${updated.category}")
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false, sheetError = e.message ?: "Gagal mengubah kategori") }
            }
        }
    }

    fun clearSheetError() {
        _state.update { it.copy(sheetError = null) }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }
}
