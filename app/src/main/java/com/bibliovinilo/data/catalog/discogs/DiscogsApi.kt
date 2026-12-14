package com.bibliovinilo.data.catalog.discogs

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de catálogo de Discogs (plan técnico §3.1). La autenticación, el User-Agent
 * y el límite de peticiones los pone el cliente HTTP (T-20).
 */
interface DiscogsApi {

    @GET("database/search")
    suspend fun search(
        @Query("barcode") barcode: String? = null,
        @Query("q") query: String? = null,
        @Query("catno") catno: String? = null,
        @Query("type") type: String = "release",
        @Query("format") format: String = "Vinyl",
        @Query("per_page") perPage: Int = 50,
    ): DiscogsSearchResponse

    /** Cuerpo en bruto: se guarda tal cual en `raw_json` (P-04). */
    @GET("releases/{id}")
    suspend fun getRelease(@Path("id") id: String): ResponseBody

    companion object {
        const val BASE_URL = "https://api.discogs.com/"
    }
}
