package com.bibliovinilo.data.auth

import com.bibliovinilo.data.network.DiscogsAuthInterceptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

/** T-24 / RF-14: comprobación de un token nuevo antes de guardarlo. */
class DiscogsTokenValidatorTest {

    private val server = MockWebServer()
    private val token = "test-token-not-real"

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    /** Con el interceptor de la app y otro token guardado: no debe pisar la cabecera del token nuevo. */
    private fun validator() = DiscogsTokenValidator(
        OkHttpClient.Builder().addInterceptor(DiscogsAuthInterceptor({ "token-guardado" }, apiHost = "localhost")).build(),
        server.url("/").toString(),
        Dispatchers.Unconfined,
    )

    // RF-14 · Escenario: Primer uso con un token válido
    @Test
    fun `a token accepted by Discogs is valid`() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("{}").build())

        assertEquals(TokenCheck.VALID, validator().check("  $token "))

        val request = server.takeRequest()
        assertEquals("Discogs token=$token", request.headers["Authorization"])
        assertEquals("/database/search?q=vinyl&per_page=1", request.target)
        assertFalse("El token nunca va en la URL", request.target.contains(token))
    }

    // RF-14 · Escenario: Token incorrecto
    @Test
    fun `a token rejected by Discogs is invalid`() = runTest {
        server.enqueue(MockResponse.Builder().code(401).body("""{"message": "You must authenticate to access this resource."}""").build())
        assertEquals(TokenCheck.INVALID, validator().check(token))
    }

    @Test
    fun `blank or broken tokens are invalid without asking Discogs`() = runTest {
        assertEquals(TokenCheck.INVALID, validator().check("   "))
        assertEquals(TokenCheck.INVALID, validator().check("abc def"))
        assertEquals(0, server.requestCount)
    }

    // RF-14 · Escenario: Sin conexión en el primer uso
    @Test
    fun `without a connection the token cannot be checked`() = runTest {
        val url = server.url("/").toString()
        server.close()
        val offline = DiscogsTokenValidator(OkHttpClient(), url, Dispatchers.Unconfined)
        assertEquals(TokenCheck.NO_CONNECTION, offline.check(token))
    }

    @Test
    fun `a Discogs outage is not a wrong token`() = runTest {
        server.enqueue(MockResponse.Builder().code(500).build())
        assertEquals(TokenCheck.UNAVAILABLE, validator().check(token))
    }
}
