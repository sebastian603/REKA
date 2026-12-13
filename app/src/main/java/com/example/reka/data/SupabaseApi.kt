package com.example.reka.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseApi {
    @GET("rest/v1/journals?select=*")
    suspend fun getTestItems(): List<TestItem>

    @Headers("Prefer: return=representation")
    @POST("/rest/v1/journals")
    suspend fun createJournal(@Body journal: NewJournal): List<NewJournal>

    // READ: daftar jurnal favorit saja
    @GET("rest/v1/journals?select=*&favorite=eq.true&order=created_at.desc")
    suspend fun getFavorites(): List<TestItem>

    // UPDATE: tandai / lepas favorit. idFilter contoh: "eq.5"
    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/journals")
    suspend fun updateFavorite(
        @Query("id") idFilter: String,
        @Body body: FavoriteUpdate
    ): List<TestItem>

    // UPDATE: tandai favorit + kategori sekaligus
    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/journals")
    suspend fun updateFavoriteWithCategory(
        @Query("id") idFilter: String,
        @Body body: FavoriteWithCategory
    ): List<TestItem>

    // UPDATE: ubah kategori jurnal
    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/journals")
    suspend fun updateCategory(
        @Query("id") idFilter: String,
        @Body body: CategoryUpdate
    ): List<TestItem>

    // UPDATE: edit isi jurnal (judul, deskripsi, kategori, foto, favorit)
    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/journals")
    suspend fun updateJournal(
        @Query("id") idFilter: String,
        @Body body: JournalUpdate
    ): List<TestItem>

    // UPLOAD: kirim foto ke Supabase Storage (bucket journal-images)
    @POST("storage/v1/object/journal-images/{name}")
    suspend fun uploadImage(
        @Path("name") name: String,
        @Body body: RequestBody
    ): ResponseBody

    @Headers("Prefer: return=representation")
    @DELETE("rest/v1/journals")
    suspend fun deleteJournal(@Query("id") idFilter: String): List<TestItem>
}