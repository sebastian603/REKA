package com.example.reka.data

import kotlinx.serialization.Serializable

/** Body PATCH untuk menandai / melepas favorit */
@Serializable
data class FavoriteUpdate(val favorite: Boolean)

/** Body PATCH: tandai favorit sekaligus menentukan kategorinya (1 request) */
@Serializable
data class FavoriteWithCategory(val favorite: Boolean, val category: String)

/** Body PATCH untuk mengubah kategori */
@Serializable
data class CategoryUpdate(val category: String)
