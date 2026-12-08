package com.example.reka.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Hasil memuat favorit. fromCache = true berarti data diambil dari SQLite (offline). */
data class FavoriteResult(val items: List<TestItem>, val fromCache: Boolean)

/**
 * Jembatan antara ViewModel dan sumber data.
 * Alur: ViewModel -> Repository -> Retrofit (server) / SQLite (cache)
 */
class JournalRepository(context: Context) {
    private val api: SupabaseApi = ApiClient.api
    private val cache = FavoriteCache.get(context)
    private val uploader = ImageUploader(context)

    /** Unggah foto dari galeri ke Supabase Storage, hasilnya URL publik foto itu */
    suspend fun uploadImage(uri: Uri): String = uploader.upload(uri)

    /** PATCH isi jurnal (edit), lalu sinkronkan cache */
    suspend fun updateJournal(
        id: Long,
        title: String,
        description: String?,
        favorite: Boolean,
        category: String,
        imageUrl: String?
    ): TestItem {
        val body = JournalUpdate(title, description, favorite, category.trim(), imageUrl)
        val updated = api.updateJournal("eq.$id", body).firstOrNull()
            ?: throw IllegalStateException("Perubahan ditolak server. Cek policy UPDATE di Supabase.")
        withContext(Dispatchers.IO) {
            if (updated.favorite) cache.upsert(updated) else cache.remove(updated.id)
        }
        return updated
    }

    /** GET favorit dari server. Kalau gagal (offline), pakai cache SQLite. */
    suspend fun loadFavorites(): FavoriteResult {
        return try {
            val remote = api.getFavorites()
            withContext(Dispatchers.IO) { cache.replaceAll(remote) }
            FavoriteResult(remote, fromCache = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val local = withContext(Dispatchers.IO) { cache.getAll() }
            if (local.isEmpty()) throw e
            FavoriteResult(local, fromCache = true)
        }
    }

    /**
     * PATCH status favorit, lalu sinkronkan cache.
     * Kalau category diisi, kategori ikut disimpan dalam request yang sama.
     */
    suspend fun setFavorite(id: Long, favorite: Boolean, category: String? = null): TestItem {
        val result = if (category == null) {
            api.updateFavorite("eq.$id", FavoriteUpdate(favorite))
        } else {
            api.updateFavoriteWithCategory("eq.$id", FavoriteWithCategory(favorite, category.trim()))
        }
        val updated = result.firstOrNull()
            ?: throw IllegalStateException("Perubahan ditolak server. Cek policy UPDATE di Supabase.")
        withContext(Dispatchers.IO) {
            if (updated.favorite) cache.upsert(updated) else cache.remove(id)
        }
        return updated
    }

    /** PATCH kategori jurnal, lalu sinkronkan cache kalau jurnalnya favorit */
    suspend fun setCategory(id: Long, category: String): TestItem {
        val updated = api.updateCategory("eq.$id", CategoryUpdate(category.trim())).firstOrNull()
            ?: throw IllegalStateException("Perubahan ditolak server. Cek policy UPDATE di Supabase.")
        withContext(Dispatchers.IO) {
            if (updated.favorite) cache.upsert(updated)
        }
        return updated
    }
}
