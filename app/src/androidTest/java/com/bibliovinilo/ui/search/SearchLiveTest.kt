package com.bibliovinilo.ui.search

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.catalog.FallbackCatalogProvider
import com.bibliovinilo.data.catalog.discogs.DiscogsCatalogProvider
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzCatalogProvider
import com.bibliovinilo.data.network.HttpClientFactory
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** T-32: búsqueda manual y ediciones de una obra contra los catálogos reales (`-e live true`). */
@RunWith(AndroidJUnit4::class)
class SearchLiveTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var catalog: CatalogProvider

    @Before
    fun setUp() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("live") == "true")
        val client = HttpClientFactory.create(BuildConfig.USER_AGENT, BuildConfig.DEV_DISCOGS_TOKEN)
        val json = CatalogModule.provideJson()
        catalog = FallbackCatalogProvider(
            DiscogsCatalogProvider(CatalogModule.provideDiscogsApi(client, json), json),
            MusicBrainzCatalogProvider(
                CatalogModule.provideMusicBrainzApi(client, json),
                CatalogModule.provideCoverArtArchiveApi(client, json),
                json,
            ),
        )
    }

    private fun capture(name: String) {
        Thread.sleep(5_000) // Miniaturas de Coil.
        compose.waitForIdle()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, name)
        file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun realTextSearchThenItsWorkEditions() {
        val search = SearchViewModel(SavedStateHandle(mapOf("query" to "pink floyd dark side")), catalog)
        compose.setContent {
            BiblioViniloTheme {
                val results by search.results.collectAsStateWithLifecycle()
                SearchContent("pink floyd dark side", "", results, {}, {}, {}, {}, {}, {}, {}, {})
            }
        }
        compose.waitUntil(20_000) { search.results.value is PagedState.Loaded }
        val found = search.results.value as PagedState.Loaded
        assertTrue(found.items.size >= 20 && found.hasMore)
        val work = found.items.first { it.workId != null }
        capture("search.png")

        search.loadMore()
        compose.waitUntil(20_000) { (search.results.value as PagedState.Loaded).items.size > found.items.size }

        val editions = WorkEditionsViewModel(
            SavedStateHandle(mapOf("workId" to work.workId, "title" to work.title, "artist" to work.artist)),
            catalog,
        )
        compose.waitUntil(20_000) { editions.editions.value is PagedState.Loaded }
        val loaded = editions.editions.value as PagedState.Loaded
        assertTrue("Ediciones: ${loaded.totalItems}", (loaded.totalItems ?: 0) >= 100 && loaded.items.size == 100)
    }

    @Test
    fun captureWorkEditions() {
        val editions = WorkEditionsViewModel(
            SavedStateHandle(mapOf("workId" to "10362", "title" to "The Dark Side Of The Moon", "artist" to "Pink Floyd")),
            catalog,
        )
        compose.setContent {
            BiblioViniloTheme {
                val state by editions.editions.collectAsStateWithLifecycle()
                WorkEditionsContent(editions.title, editions.artist, state, {}, {}, {}, {})
            }
        }
        compose.waitUntil(20_000) { editions.editions.value is PagedState.Loaded }
        capture("work.png")
    }
}
