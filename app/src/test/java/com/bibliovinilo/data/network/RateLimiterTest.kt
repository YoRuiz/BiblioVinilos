package com.bibliovinilo.data.network

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-20 / RNF-05: como mucho 60 peticiones por minuto a Discogs. */
class RateLimiterTest {

    @Test
    fun `sixty requests in a minute go out without waiting`() {
        val time = FakeTime()
        val limiter = RateLimiter(60, 60_000, time, time)
        repeat(60) { limiter.acquire() }
        assertEquals(emptyList<Long>(), time.sleeps)
    }

    @Test
    fun `the 61st request waits until the oldest one leaves the window`() {
        val time = FakeTime()
        val limiter = RateLimiter(60, 60_000, time, time)
        repeat(60) {
            limiter.acquire()
            time.now += 100 // 60 peticiones en 6 s
        }
        limiter.acquire()
        // La primera salió en t=0; ahora t=6000 → espera 54 s.
        assertEquals(listOf(54_000L), time.sleeps)
    }

    @Test
    fun `never more than the limit in any sliding window`() {
        val time = FakeTime()
        val limiter = RateLimiter(5, 1_000, time, time)
        val sentAt = mutableListOf<Long>()
        repeat(23) {
            limiter.acquire()
            sentAt += time.now
            time.now += 37
        }
        sentAt.forEach { start ->
            val inWindow = sentAt.count { it >= start && it < start + 1_000 }
            assert(inWindow <= 5) { "$inWindow peticiones en la ventana que empieza en $start" }
        }
    }
}
