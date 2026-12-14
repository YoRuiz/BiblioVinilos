package com.bibliovinilo.data.catalog.musicbrainz

import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.CatalogSourceId
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * T-22: adaptador de MusicBrainz + Cover Art Archive con respuestas reales grabadas el
 * 2026-12-14 (`src/test/resources/musicbrainz`, `coverart`). Nunca contra la red.
 */
class MusicBrainzCatalogProviderTest {

    private val server = MockWebServer()
    private val json = CatalogModule.provideJson()
    private val requests = mutableListOf<RecordedRequest>()

    /** Respuestas por prefijo de ruta: "/ws/2/release?…", "/ws/2/release/{id}", "/caa/release/{id}". */
    private val routes = linkedMapOf<String, MockResponse>()
    private lateinit var provider: MusicBrainzCatalogProvider

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                synchronized(requests) { requests += request }
                val path = request.url.encodedPath
                return routes.entries.firstOrNull { path.startsWith(it.key) }?.value
                    ?: MockResponse.Builder().code(404).body("ruta no simulada: $path").build()
            }
        }
        server.start()
        val client = OkHttpClient()
        val api = retrofitForTest(server.url("/ws/2/").toString(), client).create(MusicBrainzApi::class.java)
        val coverArt = retrofitForTest(server.url("/caa/").toString(), client).create(CoverArtArchiveApi::class.java)
        provider = MusicBrainzCatalogProvider(api, coverArt, json)
    }

    @After
    fun tearDown() = server.close()

    private fun retrofitForTest(baseUrl: String, client: OkHttpClient) = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private fun fixture(path: String): String =
        requireNotNull(javaClass.classLoader?.getResource(path)) { "Falta el fixture $path" }.readText()

    private fun route(prefix: String, body: String, code: Int = 200) {
        routes[prefix] = MockResponse.Builder().code(code).body(body).build()
    }

    private val mbid = "3df425d2-b33e-424c-acd3-d949ea09e2c8"

    @Test
    fun `barcode search returns the editions sharing the code`() = runTest {
        route("/ws/2/release", fixture("musicbrainz/search_barcode_5099902987613.json"))

        val results = provider.searchByBarcode("5099902987613")

        assertEquals(3, results.size)
        val first = results.first()
        assertEquals(CatalogSourceId.MUSICBRAINZ, first.source)
        assertEquals(mbid, first.externalId)
        assertEquals("Pink Floyd", first.artist)
        assertEquals("The Dark Side of the Moon", first.title)
        assertEquals(2016, first.year)
        assertEquals("Pink Floyd Records", first.label)
        assertEquals("PFRLP8", first.catalogNumber)
        assertEquals("12\" Vinyl", first.formats.single().name)
        assertEquals(1, first.formats.single().quantity)
        assertEquals("f5093c06-23e3-404f-aeaa-40f72885ee3a", first.masterId)
        assertEquals("https://coverartarchive.org/release/$mbid/front-250", first.thumbUrl)

        val query = requireNotNull(requests.single().url.queryParameter("query"))
        assertTrue(query, query.startsWith("barcode:5099902987613 AND "))
        assertTrue(query, query.contains("format:\"12\\\" Vinyl\""))
        assertEquals("json", requests.single().url.queryParameter("fmt"))
    }

    @Test
    fun `results with another barcode are discarded but UPC and EAN forms match`() = runTest {
        route(
            "/ws/2/release",
            """{"count":3,"releases":[
                {"id":"a","title":"Exacto","barcode":"0888751842519"},
                {"id":"b","title":"Otro","barcode":"0888751842526"},
                {"id":"c","title":"Sin código"}
            ]}""",
        )
        // Escaneado como UPC-A (12 dígitos); MusicBrainz lo guarda como EAN-13 con 0 inicial.
        assertEquals(listOf("a"), provider.searchByBarcode("888751842519").map { it.externalId })
    }

    @Test
    fun `unknown barcode returns no results`() = runTest {
        route("/ws/2/release", fixture("musicbrainz/search_empty.json"))
        assertEquals(emptyList<Any>(), provider.searchByBarcode("4006381333931"))
    }

    @Test
    fun `invalid barcode never reaches MusicBrainz`() = runTest {
        assertEquals(emptyList<Any>(), provider.searchByBarcode("0000000000000"))
        assertEquals(0, requests.size)
    }

    @Test
    fun `text search requires every word in title or artist and only vinyl`() = runTest {
        route("/ws/2/release", fixture("musicbrainz/search_text_dark_side_vinyl.json"))

        val page = provider.searchByText("dark side floyd", catno = "SHVL 804")
        val results = page.items
        assertEquals(37, page.totalItems)
        assertEquals(PageToken(CatalogSourceId.MUSICBRAINZ, 2), page.next)

        assertEquals(25, results.size)
        assertTrue(results.all { r -> r.formats.all { it.name.contains("Vinyl") } })
        val query = requireNotNull(requests.single().url.queryParameter("query"))
        assertTrue(query, query.contains("(release:dark OR artist:dark) AND (release:side OR artist:side)"))
        assertTrue(query, query.contains("catno:\"SHVL 804\""))
    }

    @Test
    fun `second text page uses the offset`() = runTest {
        route("/ws/2/release", fixture("musicbrainz/search_text_dark_side_vinyl.json"))
        val page = provider.searchByText("dark side floyd", after = PageToken(CatalogSourceId.MUSICBRAINZ, 2))
        assertEquals("25", requests.single().url.queryParameter("offset"))
        // 37 resultados: la segunda página de 25 es la última.
        assertEquals(null, page.next)
    }

    @Test
    fun `work editions browse the release group and keep only vinyl`() = runTest {
        route("/ws/2/release", fixture("musicbrainz/release_group_f5093c06.json"))

        val page = provider.getWorkEditions("f5093c06-23e3-404f-aeaa-40f72885ee3a")

        assertEquals(25, page.items.size)
        assertTrue(page.items.all { r -> r.formats.any { it.name.contains("Vinyl") } })
        assertEquals(null, page.totalItems)
        assertEquals(PageToken(CatalogSourceId.MUSICBRAINZ, 2), page.next)
        val url = requests.single().url
        assertEquals("f5093c06-23e3-404f-aeaa-40f72885ee3a", url.queryParameter("release-group"))
        assertEquals("labels+media", url.queryParameter("inc"))
    }

    @Test
    fun `release detail combines MusicBrainz data with Cover Art Archive images`() = runTest {
        route("/ws/2/release/$mbid", fixture("musicbrainz/release_3df425d2.json"))
        route("/caa/release/$mbid", fixture("coverart/release_3df425d2.json"))

        val detail = provider.getRelease(mbid)

        assertEquals("The Dark Side of the Moon", detail.title)
        assertEquals("Pink Floyd", detail.artistDisplay)
        assertEquals(false, detail.isVarious)
        assertEquals(2016, detail.year)
        assertEquals(1973, detail.originalYear)
        assertEquals("2016-11-04", detail.released)
        assertEquals("XE", detail.country)
        assertEquals("PFRLP8", detail.labels.first().catalogNumber)
        assertEquals(listOf("5099902987613"), detail.barcodes)
        assertEquals(10, detail.tracklist.size)
        assertEquals("A1", detail.tracklist.first().position)
        assertEquals("Speak to Me", detail.tracklist.first().title)
        assertEquals("1:08", detail.tracklist.first().duration)
        assertTrue(detail.genres.isNotEmpty() && detail.genres.size <= 5)
        assertEquals(17, detail.images.size)
        assertEquals("primary", detail.images.first().type)
        assertTrue("Todas las imágenes por https", detail.images.all { it.url.startsWith("https://") })
        assertEquals("https://musicbrainz.org/release/$mbid", detail.sourceUrl)
        assertEquals(fixture("musicbrainz/release_3df425d2.json"), detail.rawJson)
    }

    @Test
    fun `release without cover art still loads (P-03)`() = runTest {
        route("/ws/2/release/$mbid", fixture("musicbrainz/release_3df425d2.json"))
        route("/caa/release/$mbid", fixture("coverart/not_found.html"), code = 404)

        val detail = provider.getRelease(mbid)

        assertEquals("The Dark Side of the Moon", detail.title)
        assertEquals(emptyList<Any>(), detail.images)
    }

    @Test
    fun `a busy MusicBrainz is reported as rate limited`() = runTest {
        route("/ws/2/release", fixture("musicbrainz/busy_503.json"), code = 503)
        try {
            provider.searchByText("pink floyd")
            fail("Esperaba RateLimited")
        } catch (e: CatalogException.RateLimited) {
            // Correcto: la capa superior lo trata como "inténtalo más tarde".
        }
    }

    @Test
    fun `musicbrainz ids are recognised by their uuid format`() {
        assertTrue(MusicBrainzCatalogProvider.isMusicBrainzId(mbid))
        assertEquals(false, MusicBrainzCatalogProvider.isMusicBrainzId("9287809"))
    }
}
