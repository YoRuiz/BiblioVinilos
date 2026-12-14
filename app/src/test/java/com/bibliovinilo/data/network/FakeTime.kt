package com.bibliovinilo.data.network

/** Reloj y espera simulados: dormir avanza el reloj y queda registrado. */
internal class FakeTime(var now: Long = 0) : Ticker, Sleeper {
    val sleeps = mutableListOf<Long>()
    override fun nowMillis(): Long = now
    override fun sleep(millis: Long) {
        sleeps += millis
        now += millis
    }
}
