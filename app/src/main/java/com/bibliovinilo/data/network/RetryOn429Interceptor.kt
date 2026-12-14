package com.bibliovinilo.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Reintenta ante `429 Too Many Requests` (RNF-05): espera lo que indique `Retry-After`
 * (en segundos, con un tope) o, si no viene, una espera exponencial 1 s, 2 s, 4 s…
 * Tras [maxRetries] reintentos devuelve el último 429 para que la capa superior degrade (P-03).
 */
class RetryOn429Interceptor(
    private val maxRetries: Int = 3,
    private val initialBackoffMillis: Long = 1_000,
    private val maxWaitMillis: Long = 60_000,
    private val sleeper: Sleeper = Sleeper.SYSTEM,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var attempt = 0
        while (response.code == TOO_MANY_REQUESTS && attempt < maxRetries) {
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
        const val TOO_MANY_REQUESTS = 429
    }
}
