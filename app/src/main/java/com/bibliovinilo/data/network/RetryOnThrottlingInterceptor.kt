package com.bibliovinilo.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Reintenta cuando el servidor pide bajar el ritmo (RNF-05):
 * - `429 Too Many Requests` (Discogs).
 * - `503 Service Unavailable` (MusicBrainz lo usa al superar su límite o cuando está saturado).
 *
 * Espera lo que indique `Retry-After` (en segundos, con un tope) o, si no viene, una espera
 * exponencial 1 s, 2 s, 4 s… Tras [maxRetries] reintentos devuelve la última respuesta para que
 * la capa superior degrade (P-03).
 */
class RetryOnThrottlingInterceptor(
    private val maxRetries: Int = 3,
    private val initialBackoffMillis: Long = 1_000,
    private val maxWaitMillis: Long = 60_000,
    private val sleeper: Sleeper = Sleeper.SYSTEM,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var attempt = 0
        while (response.code in RETRYABLE_CODES && attempt < maxRetries) {
            val wait = waitMillis(response.header("Retry-After"), attempt)
            response.close()
            sleeper.sleep(wait)
            attempt++
            response = chain.proceed(chain.request())
        }
        return response
    }

    private fun waitMillis(retryAfter: String?, attempt: Int): Long {
        val fromHeader = retryAfter?.trim()?.toLongOrNull()?.takeIf { it >= 0 }?.times(1_000)
        val backoff = initialBackoffMillis shl attempt
        return (fromHeader ?: backoff).coerceAtMost(maxWaitMillis)
    }

    private companion object {
        val RETRYABLE_CODES = setOf(429, 503)
    }
}
