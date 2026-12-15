package com.bibliovinilo.data.network

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** T-20: cabeceras, token solo para Discogs y reintento ante 429 (RNF-05, P-07, P-08). */
class HttpClientTest {

    private val server = MockWebServer()
    private val time = FakeTime()
    private val token = "test-token-not-real"

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    /** El servidor de pruebas hace de API de Discogs en "localhost"; "127.0.0.1" es otro host. */
    private fun client(maxRetries: Int = 3, limits: Map<String, RateLimiter> = emptyMap()): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(UserAgentInterceptor("BiblioVinilo/0.1 test"))
            .addInterceptor(DiscogsAuthInterceptor(token, apiHost = "localhost"))
            .addInterceptor(RetryOnThrottlingInterceptor(maxRetries = maxRetries, sleeper = time))
            .addInterceptor(RateLimitInterceptor(limits))
            .build()

    private fun get(client: OkHttpClient, host: String = "localhost", path: String = "/database/search?q=x"): Int {
        val url = server.url(path).newBuilder().host(host).build()
        return client.newCall(Request.Builder().url(url).build()).execute().use { it.code }
    }

    private fun ok() = MockResponse.Builder().code(200).body("{}").build()
    private fun tooMany(retryAfter: String? = null) = MockResponse.Builder().code(429).apply {
        if (retryAfter != null) addHeader("Retry-After", retryAfter)
    }.build()

    @Test
    fun `every request carries the identifying user agent`() {
        server.enqueue(ok())
        server.enqueue(ok())
        val client = client()
        get(client)
        get(client, host = "127.0.0.1")
        repeat(2) { assertEquals("BiblioVinilo/0.1 test", server.takeRequest().headers["User-Agent"]) }
    }

    @Test
    fun `discogs requests are authenticated in the header, never in the url`() {
        server.enqueue(ok())
        get(client())
        val request = server.takeRequest()
        assertEquals("Discogs token=$token", request.headers["Authorization"])
        assertFalse(request.url.toString().contains(token))
    }

    @Test
    fun `other hosts never receive the token`() {
        server.enqueue(ok())
        get(client(), host = "127.0.0.1")
        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `without a token requests go out unauthenticated`() {
        server.enqueue(ok())
        val client = OkHttpClient.Builder()
            .addInterceptor(DiscogsAuthInterceptor(token = "", apiHost = "localhost"))
            .build()
        get(client)
        assertNull(server.takeRequest().headers["Authorization"])
    }

    // RF-14 · Escenario: Discogs rechaza el token guardado
    @Test
    fun `a 401 to the stored token is reported`() {
        val rejected = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(DiscogsAuthInterceptor({ token }, apiHost = "localhost", onRejected = { rejected += it }))
            .build()
        server.enqueue(MockResponse.Builder().code(401).build())
        server.enqueue(ok())
        assertEquals(401, get(client))
        assertEquals(200, get(client))
        assertEquals(listOf(token), rejected)
    }

    @Test
    fun `a request with its own token keeps it`() {
        val client = OkHttpClient.Builder().addInterceptor(DiscogsAuthInterceptor({ token }, apiHost = "localhost")).build()
        server.enqueue(MockResponse.Builder().code(401).build())
        val request = Request.Builder().url(server.url("/database/search?q=x"))
            .header("Authorization", "Discogs token=nuevo").build()
        client.newCall(request).execute().close()
        assertEquals("Discogs token=nuevo", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `the stored token is read on every request`() {
        var stored: String? = null
        val client = OkHttpClient.Builder().addInterceptor(DiscogsAuthInterceptor({ stored }, apiHost = "localhost")).build()
        server.enqueue(ok())
        server.enqueue(ok())
        get(client)
        stored = token
        get(client)
        assertNull(server.takeRequest().headers["Authorization"])
        assertEquals("Discogs token=$token", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `token does not leak through toString`() {
        assertFalse(DiscogsAuthInterceptor(token).toString().contains(token))
    }

    @Test
    fun `429 with Retry-After waits that long and retries`() {
        server.enqueue(tooMany(retryAfter = "2"))
        server.enqueue(ok())
        assertEquals(200, get(client()))
        assertEquals(listOf(2_000L), time.sleeps)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `429 without Retry-After backs off exponentially`() {
        repeat(3) { server.enqueue(tooMany()) }
        server.enqueue(ok())
        assertEquals(200, get(client()))
        assertEquals(listOf(1_000L, 2_000L, 4_000L), time.sleeps)
    }

    @Test
    fun `gives up after the maximum retries and returns the 429`() {
        repeat(4) { server.enqueue(tooMany(retryAfter = "1")) }
        assertEquals(429, get(client(maxRetries = 3)))
        assertEquals(4, server.requestCount)
    }

    @Test
    fun `an absurd Retry-After is capped`() {
        server.enqueue(tooMany(retryAfter = "3600"))
        server.enqueue(ok())
        assertEquals(200, get(client()))
        assertEquals(listOf(60_000L), time.sleeps)
    }

    @Test
    fun `retries also go through the rate limiter`() {
        server.enqueue(tooMany(retryAfter = "0"))
        server.enqueue(ok())
        // 1 petición por 10 s para "localhost": el reintento inmediato debe esperar al limitador.
        val limiter = RateLimiter(maxRequests = 1, windowMillis = 10_000, ticker = time, sleeper = time)
        assertEquals(200, get(client(limits = mapOf("localhost" to limiter))))
        assertEquals(listOf(0L, 10_000L), time.sleeps)
    }

    @Test
    fun `hosts without a configured limit are not throttled`() {
        repeat(5) { server.enqueue(ok()) }
        val limiter = RateLimiter(maxRequests = 1, windowMillis = 10_000, ticker = time, sleeper = time)
        val client = client(limits = mapOf("localhost" to limiter))
        repeat(5) { get(client, host = "127.0.0.1") }
        assertEquals(emptyList<Long>(), time.sleeps)
    }

    @Test
    fun `production client limits discogs and musicbrainz`() {
        assertEquals(60, HttpClientFactory.DISCOGS_MAX_REQUESTS_PER_MINUTE)
        assertEquals(1_000L, HttpClientFactory.MUSICBRAINZ_MIN_INTERVAL_MILLIS)
        assertEquals(setOf("api.discogs.com", "musicbrainz.org"), HttpClientFactory.defaultLimits().keys)
    }

    @Test
    fun `503 from a busy server is retried like a 429`() {
        server.enqueue(MockResponse.Builder().code(503).body("""{"error": "busy"}""").build())
        server.enqueue(ok())
        assertEquals(200, get(client()))
        assertEquals(listOf(1_000L), time.sleeps)
    }

    @Test
    fun `other server errors are not retried`() {
        server.enqueue(MockResponse.Builder().code(500).build())
        assertEquals(500, get(client()))
        assertEquals(1, server.requestCount)
    }
}
