package com.bibliovinilo.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** T-60 / RF-10: la cara del vinilo que usan la estantería y la textura del visor 3D. */
@RunWith(AndroidJUnit4::class)
class VinylDrawingTest {

    private val size = 256
    private val red = VinylColor("red", "#C0392B", VinylFinish.SOLID)

    private fun ImageBitmap.alphaAt(x: Int, y: Int) = asAndroidBitmap().getPixel(x, y) ushr 24
    private fun ImageBitmap.rgbAt(x: Int, y: Int) = asAndroidBitmap().getPixel(x, y) and 0xFFFFFF

    @Test
    fun theTextureIsARoundDiscWithAHole() {
        val face = renderVinylFace(red, seed = 1, picture = null, label = null, sizePx = size)
        assertEquals(size, face.width)
        assertEquals("Fuera del disco es transparente", 0, face.alphaAt(2, 2))
        assertEquals("El agujero central es transparente", 0, face.alphaAt(size / 2, size / 2))
        assertEquals("El disco es opaco", 255, face.alphaAt(size / 2, 6))
    }

    @Test
    fun theDiscHasItsColor() {
        val face = renderVinylFace(red, seed = 1, picture = null, label = null, sizePx = size)
        // Entre dos surcos, cerca del borde: el color del vinilo.
        val rgb = face.rgbAt(size / 2, 3)
        assertEquals(0xC0392B, rgb)
    }

    @Test
    fun translucentVinylLetsLightThrough() {
        val clear = VinylColor("clear", "#C0392B", VinylFinish.TRANSLUCENT)
        val face = renderVinylFace(clear, seed = 1, picture = null, label = null, sizePx = size)
        val alpha = face.alphaAt(size / 2, 3)
        assertTrue("alpha=$alpha", alpha in 100..180)
    }

    // RF-10: picture disc, la imagen como textura del disco (T-62)
    @Test
    fun aPictureDiscShowsTheImageAcrossTheDisc() {
        val picture = VinylColor("picture", "#1F1C19", VinylFinish.PICTURE)
        val green = ImageBitmap(8, 8).also { it.asAndroidBitmap().eraseColor(0xFF33AA55.toInt()) }
        val face = renderVinylFace(picture, seed = 1, picture = green, label = null, sizePx = size)
        // Entre la etiqueta y el borde, donde un vinilo normal tendría su color.
        val rgb = face.rgbAt(size / 2, size / 8)
        assertTrue("rgb=%06X".format(rgb), near(rgb, 0x33AA55))
        assertEquals("Sigue siendo un disco redondo", 0, face.alphaAt(2, 2))
    }

    /** Los surcos se pintan encima con poca opacidad: el color se parece, no es idéntico. */
    private fun near(rgb: Int, expected: Int): Boolean = (0..2).all { shift ->
        val a = (rgb shr (shift * 8)) and 0xFF
        val b = (expected shr (shift * 8)) and 0xFF
        kotlin.math.abs(a - b) <= 40
    }

    @Test
    fun theLabelUsesTheGivenImage() {
        val blue = ImageBitmap(8, 8).also { it.asAndroidBitmap().eraseColor(0xFF2255AA.toInt()) }
        val face = renderVinylFace(red, seed = 1, picture = null, label = blue, sizePx = size)
        // Dentro de la etiqueta (radio 0,34) y fuera del agujero (radio 0,04).
        assertEquals(0x2255AA, face.rgbAt(size / 2 + size / 8, size / 2))
    }
}
