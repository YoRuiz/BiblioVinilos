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
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * T-31: el flujo de RF-02 contra los catálogos reales (solo con `-e live true`). Guarda una
 * captura en `files/results.png` de la app de pruebas para revisar el diseño.
 */
@RunWith(AndroidJUnit4::class)
class BarcodeResultsLiveTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun requireLive() = assumeTrue(InstrumentationRegistry.getArguments().getString("live") == "true")

    @Test
    fun realBarcodeShowsTheEditionSelector() {
        val client = HttpClientFactory.create(BuildConfig.USER_AGENT, BuildConfig.DEV_DISCOGS_TOKEN)
        val json = CatalogModule.provideJson()
        val catalog = FallbackCatalogProvider(
            DiscogsCatalogProvider(CatalogModule.provideDiscogsApi(client, json), json),
            MusicBrainzCatalogProvider(
                CatalogModule.provideMusicBrainzApi(client, json),
                CatalogModule.provideCoverArtArchiveApi(client, json),
                json,
            ),
        )
        val viewModel = BarcodeResultsViewModel(SavedStateHandle(mapOf("barcode" to "5099902987613")), catalog)

        compose.setContent {
            BiblioViniloTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                BarcodeResultsContent("5099902987613", state, {}, {}, {}, {}, {})
            }
        }
        compose.waitUntil(timeoutMillis = 20_000) { viewModel.state.value is BarcodeSearchState.Multiple }
        val candidates = (viewModel.state.value as BarcodeSearchState.Multiple).candidates
        assertTrue(candidates.size >= 3)
        assertTrue(candidates.first().title.contains("Dark Side", ignoreCase = true))

        // Tiempo para que Coil descargue las miniaturas antes de la captura.
        Thread.sleep(5_000)
        compose.waitForIdle()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "results.png")
        file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
