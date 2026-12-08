package com.example.reka.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Cache offline jurnal favorit memakai SQLite.
 * Data dari server disalin ke sini, jadi daftar favorit tetap bisa dibuka tanpa internet.
 * Semua fungsi di sini memakai disk, jadi panggil dari Dispatchers.IO.
 */
class FavoriteCache private constructor(context: Context) :
    SQLiteOpenHelper(context, "reka.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY,
                user_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT,
                category TEXT NOT NULL,
                image_url TEXT,
                created_at TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    /** Ganti seluruh isi cache dengan data terbaru dari server */
    fun replaceAll(items: List<TestItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE, null, null)
            items.forEach { db.insertWithOnConflict(TABLE, null, it.toValues(), SQLiteDatabase.CONFLICT_REPLACE) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Tambah atau perbarui satu jurnal favorit */
    fun upsert(item: TestItem) {
        writableDatabase.insertWithOnConflict(TABLE, null, item.toValues(), SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Hapus satu jurnal dari cache (misalnya saat favorit dilepas) */
    fun remove(id: Long) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id.toString()))
    }

    /** Baca semua favorit, terbaru dulu */
    fun getAll(): List<TestItem> {
        val result = mutableListOf<TestItem>()
        readableDatabase.query(TABLE, null, null, null, null, null, "created_at DESC").use { c ->
            while (c.moveToNext()) result.add(c.toItem())
        }
        return result
    }

    private fun TestItem.toValues() = ContentValues().apply {
        put("id", id)
        put("user_id", userId)
        put("title", title)
        put("description", description)
        put("category", category)
        put("image_url", imageUrl)
        put("created_at", createdAt)
    }

    private fun Cursor.toItem() = TestItem(
        id = getLong(getColumnIndexOrThrow("id")),
        userId = getLong(getColumnIndexOrThrow("user_id")),
        title = getString(getColumnIndexOrThrow("title")),
        description = stringOrNull("description"),
        favorite = true,  // isi tabel ini hanya favorit
        category = getString(getColumnIndexOrThrow("category")),
        imageUrl = stringOrNull("image_url"),
        createdAt = stringOrNull("created_at")
    )

    private fun Cursor.stringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    companion object {
        private const val TABLE = "favorites"

        @Volatile
        private var instance: FavoriteCache? = null

        fun get(context: Context): FavoriteCache =
            instance ?: synchronized(this) {
                instance ?: FavoriteCache(context.applicationContext).also { instance = it }
            }
    }
}
