package com.example.reka.data

/** Daftar kategori jurnal. Item pertama dipakai sebagai default. */
val JournalCategories = listOf(
    "Catatan Harian",
    "Pembelajaran",
    "Perasaan",
    "Pengalaman",
    "Ide",
    "Lainnya"
)

/** Kategori bawaan + kategori yang pernah diketik pengguna (tanpa duplikat) */
fun categoryOptions(used: List<String>): List<String> =
    (JournalCategories + used)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
