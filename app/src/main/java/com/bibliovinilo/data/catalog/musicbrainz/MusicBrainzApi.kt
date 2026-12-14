package com.bibliovinilo.data.catalog.musicbrainz

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** API JSON de MusicBrainz (plan técnico §3.2). Sin autenticación; 1 petición/s (T-20). */
interface MusicBrainzApi {

    /** Búsqueda Lucene: ver [MusicBrainzQueries]. */
    @GET("release")
    suspend fun searchReleases(
        @Query("query") query: String,
        @Query("limit") limit: Int = SEARCH_PAGE_SIZE,
        @Query("offset") offset: Int = 0,
        @Query("fmt") format: String = "json",
    ): MbSearchResponse

    /** Todas las ediciones de un release group (obra), en páginas de [BROWSE_PAGE_SIZE] (RF-03). */
    @GET("release")
    suspend fun browseReleases(
        @Query("release-group") releaseGroup: String,
        @Query("inc") include: String = "labels+media",
        @Query("limit") limit: Int = BROWSE_PAGE_SIZE,
        @Query("offset") offset: Int = 0,
        @Query("fmt") format: String = "json",
    ): MbBrowseResponse

    /** Cuerpo en bruto: se guarda tal cual en `raw_json` (P-04). */
    @GET("release/{mbid}")
    suspend fun getRelease(
        @Path("mbid") mbid: String,
        @Query("inc") include: String = "artist-credits+labels+recordings+release-groups+genres",
        @Query("fmt") format: String = "json",
    ): ResponseBody

    companion object {
        const val BASE_URL = "https://musicbrainz.org/ws/2/"
        const val SEARCH_PAGE_SIZE = 25
        const val BROWSE_PAGE_SIZE = 100
    }
}

/** Cover Art Archive: portadas de las ediciones de MusicBrainz. Redirige a archive.org. */
interface CoverArtArchiveApi {
    @GET("release/{mbid}")
    suspend fun getImages(@Path("mbid") mbid: String): CaaResponse

    companion object {
        const val BASE_URL = "https://coverartarchive.org/"

        fun frontThumbUrl(mbid: String, size: Int = 250) = "${BASE_URL}release/$mbid/front-$size"
    }
}
