package com.bibliovinilo.data.catalog.discogs

import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.CatalogSourceId
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * T-21: adaptador de Discogs con respuestas reales grabadas el 2026-12-14
 * (`src/test/resources/discogs`). Nunca contra la red (plan técnico §8).
 */
class DiscogsCatalogProviderTest {

    private val server = MockWebServer()
    private val json: Json = CatalogModule.provideJson()
    private lateinit var provider: DiscogsCatalogProvider

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DiscogsApi::class.java)
        provider = DiscogsCatalogProvider(api, json)
    }

    @After
    fun tearDown() = server.close()

    private fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("discogs/$name")) { "Falta el fixture $name" }.readText()

    private fun respond(name: String, code: Int = 200) =
        server.enqueue(MockResponse.Builder().code(code).body(fixture(name)).build())

    private fun respondRaw(body: String, code: Int) =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    // RF-02 · Escenario: Código compartido por varias ediciones
    @Test
    fun `a barcode shared by several editions returns them all, differentiated`() = runTest {
        respond("search_barcode_5099902987613.json")

        val results = provider.searchByBarcode("5099902987613")

        assertEquals(13, results.size)
        val first = results.first()
        assertEquals(CatalogSourceId.DISCOGS, first.source)
        assertEquals("9287809", first.externalId)
        assertEquals("Pink Floyd", first.artist)
        assertEquals("The Dark Side Of The Moon", first.title)
        assertEquals(2016, first.year)
        assertEquals("Europe", first.country)
        assertEquals("Pink Floyd Records", first.label)
        assertEquals("PFRLP8", first.catalogNumber)
        assertEquals("180g, Gatefold", first.formats.single().text)
        assertTrue(first.thumbUrl!!.startsWith("https://i.discogs.com/"))
        // Diferenciadas por país, año, sello o particularidades.
        assertEquals(13, results.map { listOf(it.country, it.year, it.label, it.catalogNumber, it.formats) }.distinct().size)
    }

    @Test
    fun `barcode search asks only for vinyl releases with the normalized code`() = runTest {
        respond("search_barcode_5099902987613.json")

        provider.searchByBarcode("5 099902 987613")

        val url = server.takeRequest().url
        assertEquals("/database/search", url.encodedPath)
        assertEquals("5099902987613", url.queryParameter("barcode"))
        assertEquals("release", url.queryParameter("type"))
        assertEquals("Vinyl", url.queryParameter("format"))
        assertNull(url.queryParameter("q"))
    }

    @Test
    fun `an edition without year has a null year`() = runTest {
        respond("search_barcode_5099902987613.json")
        val undated = provider.searchByBarcode("5099902987613").single { it.externalId == "36656722" }
        assertNull(undated.year)
    }

    // RF-02 · 0 resultados
    @Test
    fun `an unknown barcode returns no results`() = runTest {
        respond("search_barcode_empty.json")
        assertEquals(emptyList<Any>(), provider.searchByBarcode("8412345678905"))
    }

    @Test
    fun `an invalid barcode never reaches Discogs`() = runTest {
        listOf("0000000000000", "123", "ABC1234567890", "").forEach {
            assertEquals(emptyList<Any>(), provider.searchByBarcode(it))
        }
        assertEquals(0, server.requestCount)
    }

    // RF-03 · Búsqueda manual por texto y número de catálogo
    @Test
    fun `text search sends the query and the catalog number`() = runTest {
        respond("search_barcode_5099902987613.json")

        provider.searchByText("  pink floyd dark side ", catno = "PFRLP8")

        val url = server.takeRequest().url
        assertEquals("pink floyd dark side", url.queryParameter("q"))
        assertEquals("PFRLP8", url.queryParameter("catno"))
        assertEquals("Vinyl", url.queryParameter("format"))
    }

    @Test
    fun `text search is paged`() = runTest {
        respond("search_text_pink_floyd_dark_side.json")

        val first = provider.searchByText("pink floyd dark side")
        assertEquals(50, first.items.size)
        assertEquals(1017, first.totalItems)
        assertEquals(PageToken(CatalogSourceId.DISCOGS, 2), first.next)
        assertEquals("1", server.takeRequest().url.queryParameter("page"))

        respond("search_text_pink_floyd_dark_side.json")
        provider.searchByText("pink floyd dark side", after = first.next)
        assertEquals("2", server.takeRequest().url.queryParameter("page"))
    }

    // RF-03 · De la obra a sus ediciones
    @Test
    fun `work editions come from the master versions, vinyl only`() = runTest {
        respond("master_10362_versions_p1.json")

        val page = provider.getWorkEditions("10362")

        assertEquals(100, page.items.size)
        assertEquals(675, page.totalItems)
        assertEquals(PageToken(CatalogSourceId.DISCOGS, 2), page.next)
        val first = page.items.first()
        assertEquals("367104", first.externalId)
        assertEquals("10362", first.masterId)
        assertEquals("The Dark Side Of The Moon", first.title)
        assertEquals(1973, first.year)
        assertEquals("US", first.country)
        assertEquals("Harvest", first.label)
        assertEquals("SMAS-11163", first.catalogNumber)
        assertEquals(listOf("LP", "Album"), first.formats.single().descriptions)
        val url = server.takeRequest().url
        assertEquals("/masters/10362/versions", url.encodedPath)
        assertEquals("Vinyl", url.queryParameter("format"))
    }

    @Test
    fun `last page of work editions has no next and unknown years are null`() = runTest {
        respond("master_10362_versions_p7.json")

        val page = provider.getWorkEditions("10362", after = PageToken(CatalogSourceId.DISCOGS, 7))

        assertNull(page.next)
        assertTrue(page.items.any { it.year == null })
        // "LP, Picture Disc, Unofficial Release": la descripción llega a las particularidades.
        assertTrue(page.items.any { "Picture Disc" in it.formats.single().descriptions })
        assertEquals("7", server.takeRequest().url.queryParameter("page"))
    }

    @Test
    fun `blank text search does not call Discogs`() = runTest {
        assertEquals(CatalogPage.EMPTY, provider.searchByText("   ", catno = " "))
        assertEquals(0, server.requestCount)
    }

    // RF-04 · Ficha completa
    @Test
    fun `release detail maps every section of the record sheet`() = runTest {
        respond("release_9287809.json")
        respond("master_10362.json")

        val detail = provider.getRelease("9287809")

        assertEquals("/releases/9287809", server.takeRequest().url.encodedPath)
        assertEquals("/masters/10362", server.takeRequest().url.encodedPath)
        assertEquals(1973, detail.originalYear)
        assertEquals("The Dark Side Of The Moon", detail.title)
        assertEquals("Pink Floyd", detail.artistDisplay)
        assertEquals(false, detail.isVarious)
        assertEquals(2016, detail.year)
        assertEquals("Europe", detail.country)
        assertEquals("2016-11-04", detail.released)
        assertTrue(detail.masterId != null)
        assertEquals(listOf("PFRLP8", "5099902987613"), detail.labels.map { it.catalogNumber })
        assertEquals(listOf("5099902987613"), detail.barcodes)
        assertTrue(detail.identifiers.any { it.type == "Matrix / Runout" })
        assertEquals("180g, Gatefold", detail.formats.single().text)
        assertEquals(listOf("LP", "Album", "Reissue", "Remastered", "Stereo"), detail.formats.single().descriptions)
        assertEquals(listOf("Rock"), detail.genres)
        assertEquals(10, detail.tracklist.size)
        assertEquals("A1", detail.tracklist.first().position)
        assertEquals("Speak To Me", detail.tracklist.first().title)
        assertEquals("1:25", detail.tracklist.first().duration)
        assertEquals(19, detail.credits.size)
        assertEquals("primary", detail.images.first().type)
        assertTrue(detail.sourceUrl!!.contains("discogs.com/release/9287809"))
        assertTrue(detail.notes!!.isNotBlank())
    }

    @Test
    fun `release keeps the original json to store as raw_json`() = runTest {
        respond("release_9287809.json")
        respond("master_10362.json")
        assertEquals(fixture("release_9287809.json"), provider.getRelease("9287809").rawJson)
    }

    @Test
    fun `if the work cannot be read the record sheet loads without original year (P-03)`() = runTest {
        respond("release_9287809.json")
        respondRaw("{}", 503)

        val detail = provider.getRelease("9287809")

        assertEquals("The Dark Side Of The Moon", detail.title)
        assertEquals(null, detail.originalYear)
    }

    // P-03 · Degradación elegante: errores tipados
    @Test
    fun `http errors become catalog exceptions`() = runTest {
        respond("release_not_found.json", code = 404)
        expect<CatalogException.NotFound> { provider.getRelease("999999999999") }

        respondRaw("""{"message": "You must authenticate to access this resource."}""", 401)
        expect<CatalogException.Unauthorized> { provider.searchByBarcode("5099902987613") }

        respondRaw("""{"message": "You are making requests too quickly."}""", 429)
        expect<CatalogException.RateLimited> { provider.searchByText("pink floyd") }

        respondRaw("oops", 502)
        val server502 = expect<CatalogException.Server> { provider.searchByText("pink floyd") }
        assertEquals(502, server502.code)
    }

    @Test
    fun `malformed json is an invalid response`() = runTest {
        respondRaw("{ esto no es json", 200)
        expect<CatalogException.InvalidResponse> { provider.getRelease("1") }
        respondRaw("[1, 2, 3]", 200)
        expect<CatalogException.InvalidResponse> { provider.searchByText("x") }
    }

    @Test
    fun `no connection is a network error`() = runTest {
        server.close()
        expect<CatalogException.Network> { provider.searchByText("pink floyd") }
    }

    private suspend inline fun <reified E : CatalogException> expect(block: suspend () -> Unit): E {
        try {
            block()
        } catch (e: CatalogException) {
            if (e is E) return e
            fail("Esperaba ${E::class.simpleName} pero fue ${e::class.simpleName}")
        }
        fail("Esperaba ${E::class.simpleName} y no hubo excepción")
        error("inalcanzable")
    }
}
