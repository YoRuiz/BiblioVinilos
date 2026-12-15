package com.bibliovinilo.ui.release

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.catalog.FallbackCatalogProvider
import com.bibliovinilo.data.catalog.discogs.DiscogsCatalogProvider
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzCatalogProvider
import com.bibliovinilo.data.network.HttpClientFactory
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** T-40: ficha completa con datos reales de Discogs y MusicBrainz (`-e live true`). */
@RunWith(AndroidJUnit4::class)
class ReleaseDetailLiveTest {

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
        compose.waitForIdle()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, name)
        file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun showAndCapture(externalId: String, prefix: String, status: ListStatus, vararg stops: String) {
        val detail = runBlocking { catalog.getRelease(externalId) }
        assertEquals(1973, detail.originalYear)
        compose.setContent { BiblioViniloTheme { ReleaseDetailContent(detail, status, onOpenSource = {}) } }
        Thread.sleep(6_000) // Portada con Coil.
        capture("$prefix-0.png")
        stops.forEachIndexed { index, text ->
            compose.onNodeWithTag(RELEASE_DETAIL_LIST).performScrollToNode(hasText(text, substring = true))
            capture("$prefix-${index + 1}.png")
        }
    }

    @Test
    fun discogsRecordSheet() =
        showAndCapture("9287809", "detail-discogs", ListStatus.LIBRARY, "Edición", "Cara B", "Créditos", "Ver en Discogs")

    @Test
    fun musicBrainzRecordSheet() =
        showAndCapture("3df425d2-b33e-424c-acd3-d949ea09e2c8", "detail-mb", ListStatus.WISHLIST, "Edición", "Ver en MusicBrainz")
}
