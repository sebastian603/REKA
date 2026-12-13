package com.example.reka.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body PATCH untuk mengedit isi jurnal. Semua field dikirim, null berarti dikosongkan. */
@Serializable
data class JournalUpdate(
    val title: String,
    val description: String?,
    val favorite: Boolean,
    val category: String,
    @SerialName("image_url")
    val imageUrl: String?
)
