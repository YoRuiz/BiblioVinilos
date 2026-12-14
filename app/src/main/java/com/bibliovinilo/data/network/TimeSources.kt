package com.bibliovinilo.data.network

import java.io.InterruptedIOException

/** Reloj monótono en milisegundos; sustituible en tests. */
fun interface Ticker {
    fun nowMillis(): Long

    companion object {
        val SYSTEM = Ticker { System.nanoTime() / 1_000_000 }
    }
}

/** Espera bloqueante (los interceptores de OkHttp corren en hilos de red); sustituible en tests. */
fun interface Sleeper {
    /** @throws InterruptedIOException si la llamada se cancela mientras espera. */
    fun sleep(millis: Long)

    companion object {
        val SYSTEM = Sleeper { millis ->
            try {
                Thread.sleep(millis)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw InterruptedIOException("Espera interrumpida").apply { initCause(e) }
            }
        }
    }
}
