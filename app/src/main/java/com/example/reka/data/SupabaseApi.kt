package com.example.reka.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApi {
    @GET("rest/v1/journals?select=*")
    suspend fun getTestItems(): List<TestItem>

    @Headers("Prefer: return=representation")
    @POST("/rest/v1/journals")
    suspend fun createJournal(@Body journal: NewJournal): List<NewJournal>

    @Headers("Prefer: return=representation")
    @DELETE("rest/v1/journals")
    suspend fun deleteJournal(@Query("id") idFilter: String): List<TestItem>
}