package com.bibliovinilo.ui.viewer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** T-61 / RF-10: la pantalla del visor, sus imágenes y la escena 3D real. */
@RunWith(AndroidJUnit4::class)
class VinylViewerContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val disc = ViewerDisc(
        title = "Folklore",
        artist = "Taylor Swift",
        coverPath = null,
        labelPath = null,
        vinyl = VinylColor("marbled", "#8E2B1F", VinylFinish.MARBLED),
        seed = 3,
    )

    // RF-10 · Escenario: Ver un disco guardado en 3D (pantalla, descripción y volver)
    @Test
    fun theViewerShowsTheRecordAndGoesBack() {
        var back = 0
        compose.setContent {
            BiblioViniloTheme {
                VinylViewerContent(disc, onBack = { back++ }) { modifier -> Box(modifier) }
            }
        }
        compose.onNodeWithText("Folklore").assertIsDisplayed()
        compose.onNodeWithText("Taylor Swift").assertIsDisplayed()
        compose.onNodeWithText("Arrastra para girar · pellizca para ampliar").assertIsDisplayed()
        compose.onNodeWithContentDescription("Vista 3D de Folklore, de Taylor Swift: la funda y el vinilo").assertExists()
        compose.onNodeWithContentDescription("Volver").performClick()
        assertEquals(1, back)
    }

    // RF-10 · Escenario: Ver un disco guardado en 3D (la escena de verdad, con el motor 3D)
    @Test
    fun theRealSceneRendersWithoutCrashing() {
        val cover = createBitmap(300, 300).apply { eraseColor(0xFF2F6F8F.toInt()) }
        compose.setContent {
            BiblioViniloTheme {
                VinylViewerContent(disc, onBack = {}) { modifier ->
                    VinylViewer(cover = cover, label = cover, vinyl = disc.vinyl, seed = disc.seed, modifier = modifier, spin = false)
                }
            }
        }
        compose.waitForIdle()
        Thread.sleep(1_500) // unos cuantos fotogramas del motor
        compose.onNodeWithTag(VINYL_VIEWER).assertIsDisplayed()
    }

    // RF-10 · Escenario: Disco sin portada
    @Test
    fun withoutCoverTheLabelShowsArtistAndTitle() {
        val images = ViewerImages.load(disc)
        val label = requireNotNull(images.label)
        assertEquals(null, images.cover)
        assertTrue("La etiqueta genérica lleva texto (no es de un solo color)", label.hasSeveralColors())
    }

    @Test
    fun theLabelPrefersItsOwnImageThenTheCover() {
        val dir = File(androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "viewer-test")
        dir.mkdirs()
        val coverFile = File(dir, "cover.png").also { save(it, 0xFF112233.toInt()) }
        val labelFile = File(dir, "label.png").also { save(it, 0xFF445566.toInt()) }
        try {
            val withLabel = ViewerImages.load(disc.copy(coverPath = coverFile.path, labelPath = labelFile.path))
            assertEquals(0xFF445566.toInt(), requireNotNull(withLabel.label).getPixel(1, 1))
            val coverOnly = ViewerImages.load(disc.copy(coverPath = coverFile.path))
            assertSame(coverOnly.cover, coverOnly.label)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun save(file: File, color: Int) = file.outputStream().use {
        createBitmap(64, 64).apply { eraseColor(color) }.compress(Bitmap.CompressFormat.PNG, 100, it)
    }

    private fun Bitmap.hasSeveralColors(): Boolean {
        val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
        return pixels.toSet().size > 2
    }
}
