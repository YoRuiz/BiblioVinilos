package com.bibliovinilo.data.catalog.musicbrainz

import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * T-S1 / RF-11: enlace de Spotify desde MusicBrainz, con respuestas reales grabadas el 2026-12-16
 * (`src/test/resources/musicbrainz/spotify`). Nunca contra la red.
 */
class MusicBrainzSpotifyFinderTest {

    private val server = MockWebServer()
    private val json = CatalogModule.provideJson()
    private val requests = mutableListOf<RecordedRequest>()
    private val routes = mutableListOf<Pair<(RecordedRequest) -> Boolean, MockResponse>>()
    private lateinit var finder: MusicBrainzSpotifyFinder

    private val ramGroup = "aa997ea0-2936-40bd-884d-3af8a0e064dc"
    private val ramAlbum = "https://open.spotify.com/album/4m2880jivSbbyEGAKfITCa"

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                synchronized(requests) { requests += request }
                return routes.firstOrNull { it.first(request) }?.second
                    ?: MockResponse.Builder().code(404).body("""{"error":"Not Found"}""").build()
            }
        }
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/ws/2/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MusicBrainzApi::class.java)
        finder = MusicBrainzSpotifyFinder(api)
    }

    @After
    fun tearDown() = server.close()

    private fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("musicbrainz/spotify/$name")) { "Falta el fixture $name" }.readText()

    private fun route(path: String, body: String, code: Int = 200, query: (RecordedRequest) -> Boolean = { true }) {
        routes += { r: RecordedRequest -> r.url.encodedPath == path && query(r) } to
            MockResponse.Builder().code(code).body(body).build()
    }

    private fun param(r: RecordedRequest, name: String) = r.url.queryParameter(name).orEmpty()

    private fun detail(
        source: CatalogSourceId = CatalogSourceId.DISCOGS,
        externalId: String = "4570366",
        masterId: String? = null,
        artist: String = "Daft Punk",
        title: String = "Random Access Memories",
        barcodes: List<String> = emptyList(),
    ) = ReleaseDetail(
        source = source, externalId = externalId, masterId = masterId, title = title, artistDisplay = artist,
        isVarious = false, year = null, country = null, released = null, labels = emptyList(), barcodes = barcodes,
        identifiers = emptyList(), formats = emptyList(), genres = emptyList(), styles = emptyList(),
        tracklist = emptyList(), credits = emptyList(), notes = null, images = emptyList(), sourceUrl = null, rawJson = "{}",
    )

    private fun ramEditionsHaveSpotify() =
        route("/ws/2/release", fixture("browse-ram-url-rels.json")) { param(it, "release-group") == ramGroup }

    // RF-11 · Escenario: Álbum encontrado (edición de Discogs con su master enlazado en MusicBrainz)
    @Test
    fun `a Discogs master linked in MusicBrainz leads to the album on Spotify`() = runTest {
        route("/ws/2/url", fixture("url-discogs-master-ram.json")) {
            param(it, "resource") == "https://www.discogs.com/master/556257"
        }
        ramEditionsHaveSpotify()

        assertEquals(ramAlbum, finder.findAlbum(detail(masterId = "556257"))?.url)
        assertEquals("url-rels", param(requests.last(), "inc"))
    }

    @Test
    fun `without a Discogs link the barcode finds the album, also as UPC`() = runTest {
        route("/ws/2/release", fixture("search-barcode-ram.json")) { param(it, "query") == "barcode:196587737313" }
        ramEditionsHaveSpotify()

        // Sin master y sin enlace a la edición (404): se pasa al código de barras.
        assertEquals(ramAlbum, finder.findAlbum(detail(masterId = "1", barcodes = listOf("1 96587 73731 3")))?.url)
        assertEquals(
            listOf("https://www.discogs.com/master/1", "https://www.discogs.com/release/4570366"),
            requests.filter { it.url.encodedPath == "/ws/2/url" }.map { param(it, "resource") },
        )
    }

    @Test
    fun `without links or barcode, artist and title must match reliably`() = runTest {
        route("/ws/2/release-group", fixture("search-rg-folklore.json"))
        route(
            "/ws/2/release",
            """{"release-count":1,"releases":[{"id":"x","relations":[{"url":{"resource":"https://open.spotify.com/album/2fenSS68JI1h4Fo296JfGr"}}]}]}""",
        ) { param(it, "release-group").isNotEmpty() }

        val found = finder.findAlbum(detail(artist = "Taylor Swift", title = "Folklore"))

        assertEquals("https://open.spotify.com/album/2fenSS68JI1h4Fo296JfGr", found?.url)
        val query = param(requests.single { it.url.encodedPath == "/ws/2/release-group" }, "query")
        assertEquals("releasegroup:\"Folklore\" AND artist:\"Taylor Swift\"", query)
    }

    // RF-11 · Escenario: Coincidencia no fiable
    @Test
    fun `a search that returns other titles gives no album`() = runTest {
        route("/ws/2/release-group", fixture("search-rg-folklore.json"))

        assertNull(finder.findAlbum(detail(artist = "Taylor Swift", title = "evermore")))
        assertEquals(0, requests.count { param(it, "release-group").isNotEmpty() })
    }

    // RF-11 · Escenario: Álbum no encontrado
    @Test
    fun `an album whose editions have no Spotify link gives no album`() = runTest {
        route("/ws/2/release", """{"release-count":2,"releases":[{"id":"a"},{"id":"b","relations":[{"url":{"resource":"https://www.discogs.com/release/1"}}]}]}""")

        assertNull(finder.findAlbum(detail(source = CatalogSourceId.MUSICBRAINZ, externalId = "mb", masterId = "group")))
        assertEquals(1, requests.size)
    }

    @Test
    fun `a MusicBrainz edition uses its own album`() = runTest {
        route("/ws/2/release", fixture("browse-hozier-url-rels.json")) { param(it, "release-group") == "hozier" }

        val found = finder.findAlbum(detail(source = CatalogSourceId.MUSICBRAINZ, externalId = "mb", masterId = "hozier"))

        assertEquals("https://open.spotify.com/album/", found?.url?.take(31))
        assertEquals(listOf("/ws/2/release"), requests.map { it.url.encodedPath })
    }

    // RF-11 · Escenario: Sin conexión / MusicBrainz no responde → el que llama abre la búsqueda
    @Test
    fun `a busy MusicBrainz is reported, not taken as not found`() = runTest {
        route("/ws/2/url", """{"error":"busy"}""", code = 503)
        try {
            finder.findAlbum(detail(masterId = "556257"))
            fail("Debía fallar")
        } catch (_: CatalogException.RateLimited) {
            // Esperado: no se guarda como «no encontrado».
        }
    }
}
