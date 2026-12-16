package com.example.reka.ui

import androidx.compose.runtime.saveable.Saver
import com.example.reka.data.TestItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Mengubah jurnal jadi teks JSON (dan sebaliknya) supaya bisa disimpan saat rotasi */
internal val TestItemSaver = Saver<TestItem?, String>(
    save = { journal -> journal?.let { Json.encodeToString(it) } },
    restore = { Json.decodeFromString<TestItem>(it) }
)
