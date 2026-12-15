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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
                VinylViewerContent(disc, cover = null, label = null, supports3d = true, onBack = { back++ }) { modifier, _ -> Box(modifier) }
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
                VinylViewerContent(disc, cover = cover, label = cover, supports3d = true, onBack = {}) { modifier, onShown ->
                    VinylViewer(
                        cover = cover,
                        label = cover,
                        vinyl = disc.vinyl,
                        seed = disc.seed,
                        modifier = modifier,
                        spin = false,
                        onReady = onShown,
                    )
                }
            }
        }
        compose.waitForIdle()
        Thread.sleep(1_500) // unos cuantos fotogramas del motor
        compose.onNodeWithTag(VINYL_VIEWER).assertIsDisplayed()
    }

    // RF-10 · Escenario: Doble LP (la escena real con dos discos, y una caja con más se queda en 4)
    @Test
    fun aDoubleLpSceneRendersWithoutCrashing() {
        val cover = createBitmap(300, 300).apply { eraseColor(0xFF2F6F8F.toInt()) }
        val double = disc.copy(discs = 2)
        compose.setContent {
            BiblioViniloTheme {
                VinylViewerContent(double, cover = cover, label = cover, supports3d = true, onBack = {}) { modifier, onShown ->
                    VinylViewer(cover, cover, double.vinyl, double.seed, modifier, discs = double.discs, spin = false, onReady = onShown)
                }
            }
        }
        compose.waitForIdle()
        Thread.sleep(1_500)
        compose.onNodeWithTag(VINYL_VIEWER).assertIsDisplayed()
    }

    // RF-10 · Escenario: Doble LP (en 2D salen los dos; una caja de 6 muestra 4)
    @Test
    fun theFlatViewerDrawsOneVinylPerDiscUpToFour() {
        var discs by mutableStateOf(2)
        compose.setContent {
            BiblioViniloTheme { VinylFlat(null, null, disc.vinyl, disc.seed, pulledOut = 1f, discs = discs) }
        }
        compose.onAllNodesWithTag(FLAT_DISC).assertCountEquals(2)
        discs = 6
        compose.onAllNodesWithTag(FLAT_DISC).assertCountEquals(MAX_DISCS_SHOWN)
        discs = 0
        compose.onAllNodesWithTag(FLAT_DISC).assertCountEquals(1)
    }

    // RF-10 · Escenario: Móvil que no puede con el 3D
    @Test
    fun withoutThreeDTheRecordIsShownFlatWithANotice() {
        var viewerComposed = false
        compose.setContent {
            BiblioViniloTheme {
                VinylViewerContent(disc, cover = null, label = null, supports3d = false, onBack = {}) { modifier, _ ->
                    viewerComposed = true
                    Box(modifier)
                }
            }
        }
        compose.onNodeWithTag(VINYL_FLAT).assertIsDisplayed()
        compose.onNodeWithText("Tu móvil no puede mostrar el disco en 3D: aquí lo tienes en 2D.").assertIsDisplayed()
        compose.onNodeWithText("Arrastra para girar · pellizca para ampliar").assertDoesNotExist()
        compose.onNodeWithTag(VINYL_VIEWER).assertDoesNotExist()
        assertEquals(false, viewerComposed)
    }

    // RNF-04: la 2D sale al instante; el 3D se crea después y la sustituye cuando ya ha pintado.
    @Test
    fun theFlatRecordShowsFirstAndTheSceneReplacesItOnceItHasDrawn() {
        var onShown: () -> Unit = {}
        compose.mainClock.autoAdvance = false
        compose.setContent {
            BiblioViniloTheme {
                VinylViewerContent(disc, cover = null, label = null, supports3d = true, onBack = {}) { modifier, shown ->
                    onShown = shown
                    Box(modifier)
                }
            }
        }
        compose.onNodeWithTag(VINYL_FLAT).assertIsDisplayed()
        compose.onNodeWithTag(VINYL_VIEWER).assertDoesNotExist()

        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag(VINYL_VIEWER).assertExists()
        compose.onNodeWithTag(VINYL_FLAT).assertExists()

        onShown()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithTag(VINYL_FLAT).assertDoesNotExist()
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
