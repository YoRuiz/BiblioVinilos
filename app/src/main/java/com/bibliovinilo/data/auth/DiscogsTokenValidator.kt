package com.bibliovinilo.data.auth

import com.bibliovinilo.data.catalog.discogs.DiscogsApi
import com.bibliovinilo.data.network.DiscogsAuthInterceptor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject

/** Resultado de comprobar un token nuevo (RF-14). */
enum class TokenCheck { VALID, INVALID, NO_CONNECTION, UNAVAILABLE }

/**
 * T-24: comprueba un token antes de guardarlo con una búsqueda mínima en el catálogo (nunca con
 * los endpoints de cuenta, P-12). Lleva su propia cabecera, así que el interceptor no la cambia.
 */
class DiscogsTokenValidator(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    @Inject
    constructor(client: OkHttpClient) : this(client, DiscogsApi.BASE_URL)

    suspend fun check(token: String): TokenCheck {
        val clean = token.trim()
        if (clean.isEmpty() || clean.any { it.isWhitespace() }) return TokenCheck.INVALID
        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("database/search")
            .addQueryParameter("q", "vinyl")
            .addQueryParameter("per_page", "1")
            .build()
        val request = Request.Builder().url(url)
            .header(DiscogsAuthInterceptor.AUTHORIZATION, "Discogs token=$clean")
            .build()
        return withContext(io) {
            try {
                client.newCall(request).execute().use { response ->
                    when {
                        response.isSuccessful -> TokenCheck.VALID
                        response.code == 401 || response.code == 403 -> TokenCheck.INVALID
                        else -> TokenCheck.UNAVAILABLE
                    }
                }
            } catch (e: IOException) {
                TokenCheck.NO_CONNECTION
            }
        }
    }
}
