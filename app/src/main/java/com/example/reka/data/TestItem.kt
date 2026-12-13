package com.example.reka.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/**
 * The shape of one row in the "journals" table, like a TypeScript type.
 *
 * @Serializable allows converting between JSON and this class.
 * "data class" is a class made for holding data.
 */
@OptIn(ExperimentalSerializationApi::class)  // needed for @JsonNames
@Serializable
data class TestItem(
    val id: Long,                     // Long = whole number

    @SerialName("user_id")            // name in the database
    val userId: Long,                 // name in Kotlin

    val title: String,

    val description: String? = null,  // "?" = can be null; "= null" = default value

    val favorite: Boolean = false,    // false if the field is missing

    val category: String = "Catatan Harian",   // kolom baru: kategori jurnal

    @SerialName("image_url")          // kolom baru: URL gambar dari internet
    val imageUrl: String? = null,

    @SerialName("created_at")         // usual Supabase column name
    @JsonNames("createdAt")           // also accepted, if your column is named this
    val createdAt: String? = null     // arrives as text, converted in DateUtils.kt
)