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
        @Query("page") page: Int = 1,
    ): DiscogsSearchResponse

    /** Ediciones de una obra, de la más antigua a la más reciente (RF-03). */
    @GET("masters/{id}/versions")
    suspend fun getMasterVersions(
        @Path("id") masterId: String,
        @Query("format") format: String = "Vinyl",
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int = 1,
    ): DiscogsVersionsResponse

    /** Cuerpo en bruto: se guarda tal cual en `raw_json` (P-04). */
    /** Obra (master): de ella sale el año original (RF-04). */
    @GET("masters/{id}")
    suspend fun getMaster(@Path("id") masterId: String): DiscogsMaster

    @GET("releases/{id}")
    suspend fun getRelease(@Path("id") id: String): ResponseBody

    companion object {
        const val BASE_URL = "https://api.discogs.com/"
    }
}
