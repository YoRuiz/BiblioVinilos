package com.bibliovinilo.data.catalog

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzCatalogProvider
import com.bibliovinilo.data.network.HttpClientFactory
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.CatalogSourceId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T-22: prueba manual contra MusicBrainz y Cover Art Archive reales, con el cliente de producción
 * (User-Agent, 1 petición/s, reintento ante 503). Solo se ejecuta con `-e live true`.
 */
@RunWith(AndroidJUnit4::class)
class MusicBrainzLiveTest {

    private lateinit var provider: MusicBrainzCatalogProvider

    @Before
    fun setUp() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("live") == "true")
        val client = HttpClientFactory.create(BuildConfig.USER_AGENT, BuildConfig.DEV_DISCOGS_TOKEN)
        val json = CatalogModule.provideJson()
        provider = MusicBrainzCatalogProvider(
            CatalogModule.provideMusicBrainzApi(client, json),
            CatalogModule.provideCoverArtArchiveApi(client, json),
            json,
        )
    }

    @Test
    fun realBarcodeSearchAndDetailWithCovers() = runBlocking {
        val results = provider.searchByBarcode("5099902987613")
        assertTrue("MusicBrainz devolvió ${results.size}", results.size >= 3)
        assertTrue(results.all { it.source == CatalogSourceId.MUSICBRAINZ && it.title.contains("Dark Side") })

        val detail = provider.getRelease("3df425d2-b33e-424c-acd3-d949ea09e2c8")
        assertEquals("Pink Floyd", detail.artistDisplay)
        assertEquals(10, detail.tracklist.size)
        assertTrue("Sin portadas de Cover Art Archive", detail.images.isNotEmpty())
    }

    @Test
    fun realTextSearchOnlyReturnsVinyl() = runBlocking {
        val results = provider.searchByText("dark side floyd").items
        assertTrue(results.size >= 10)
        assertTrue(results.all { r -> r.formats.all { it.name.contains("Vinyl") } })
    }
}
