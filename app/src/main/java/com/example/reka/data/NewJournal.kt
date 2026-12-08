package com.example.reka.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// What we send when creating a journal. No id, because the database makes it.
@Serializable
data class NewJournal(
    @SerialName("user_id")
    val userId: Long,

    val title: String,

    val description: String?,

    val favorite: Boolean,

    val category: String,

    @SerialName("image_url")
    val imageUrl: String?,

    @SerialName("created_at")  // must match your column name exactly
    val createdAt: String      // the phone's current date and time
)