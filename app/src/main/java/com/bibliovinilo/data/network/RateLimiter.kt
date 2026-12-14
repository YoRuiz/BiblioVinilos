package com.bibliovinilo.data.network

import java.util.ArrayDeque

/**
 * Ventana deslizante: como mucho [maxRequests] peticiones en cualquier intervalo de [windowMillis].
 * Si se alcanza el límite, [acquire] espera lo justo para que salga la más antigua (RNF-05).
 */
class RateLimiter(
    private val maxRequests: Int,
    private val windowMillis: Long,
    private val ticker: Ticker = Ticker.SYSTEM,
    private val sleeper: Sleeper = Sleeper.SYSTEM,
) {
    private val sent = ArrayDeque<Long>()

    init {
        require(maxRequests > 0 && windowMillis > 0)
    }

    /** Bloquea hasta que se puede enviar una petición y la registra. */
    fun acquire() {
        while (true) {
            val waitMillis = synchronized(this) {
                val now = ticker.nowMillis()
                while (sent.isNotEmpty() && now - sent.first() >= windowMillis) sent.pollFirst()
                if (sent.size < maxRequests) {
                    sent.addLast(now)
                    return
                }
                windowMillis - (now - sent.first())
            }
            sleeper.sleep(waitMillis)
        }
    }
}
