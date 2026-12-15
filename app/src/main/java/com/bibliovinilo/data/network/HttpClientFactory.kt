package com.bibliovinilo.data.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Cliente HTTP común (T-20, RNF-05). Orden de los interceptores:
 * User-Agent → token de Discogs → reintento ante 429/503 → limitador (cada reintento pasa por él).
 *
 * Sin interceptor de logging a propósito: no debe registrarse la cabecera `Authorization`.
 */
object HttpClientFactory {

    /** Discogs autenticado: 60 peticiones por minuto. */
    const val DISCOGS_MAX_REQUESTS_PER_MINUTE = 60

    const val MUSICBRAINZ_HOST = "musicbrainz.org"

    /** MusicBrainz: como mucho 1 petición por segundo (plan técnico §3.2). */
    const val MUSICBRAINZ_MIN_INTERVAL_MILLIS = 1_000L

    /** Con un token fijo (tests en vivo). */
    fun create(userAgent: String, discogsToken: String): OkHttpClient =
        create(userAgent, discogsToken = { discogsToken })

    /** La app: el token se lee del almacén en cada petición (ADR-006). */
    fun create(
        userAgent: String,
        discogsToken: () -> String?,
        onTokenRejected: (String) -> Unit = {},
        limitsByHost: Map<String, RateLimiter> = defaultLimits(),
        retry: RetryOnThrottlingInterceptor = RetryOnThrottlingInterceptor(),
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(UserAgentInterceptor(userAgent))
        .addInterceptor(DiscogsAuthInterceptor(discogsToken, onRejected = onTokenRejected))
        .addInterceptor(retry)
        .addInterceptor(RateLimitInterceptor(limitsByHost))
        .build()

    fun defaultLimits(): Map<String, RateLimiter> = mapOf(
        DiscogsAuthInterceptor.DISCOGS_API_HOST to
            RateLimiter(maxRequests = DISCOGS_MAX_REQUESTS_PER_MINUTE, windowMillis = 60_000),
        MUSICBRAINZ_HOST to RateLimiter(maxRequests = 1, windowMillis = MUSICBRAINZ_MIN_INTERVAL_MILLIS),
    )
}
