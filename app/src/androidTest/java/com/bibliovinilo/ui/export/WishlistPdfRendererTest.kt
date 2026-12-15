package com.bibliovinilo.ui.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.domain.export.PdfRecord
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** T-72 / RF-15: el PDF de verdad, abierto con el lector de PDF de Android. */
@RunWith(AndroidJUnit4::class)
class WishlistPdfRendererTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var dir: File
    private val red = Color.rgb(220, 30, 30)
    private val blue = Color.rgb(30, 60, 220)

    private companion object {
        const val TOLERANCE = 24
    }

    @Before
    fun setUp() {
        dir = File(context.cacheDir, "pdf-test").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun cover(name: String, color: Int) = File(dir, "$name.png").apply {
        outputStream().use { createBitmap(64, 64).apply { eraseColor(color) }.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }.path

    private fun render(records: List<PdfRecord>, layout: PdfLayout): File = File(dir, "wishlist.pdf").apply {
        outputStream().use { WishlistPdfRenderer(context).render(records, layout, LocalDate.of(2026, 12, 15), it) }
    }

    /** Pinta la página [index] a 1 px por punto y devuelve el color del centro de cada lado de la fila [row]. */
    private fun sides(pdf: File, index: Int, row: Int): Pair<Int, Int> =
        PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
            renderer.openPage(index).use { page ->
                val bitmap = createBitmap(page.width, page.height).apply { eraseColor(Color.WHITE) }
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val y = (WishlistPdfRenderer.CONTENT_TOP + row * WishlistPdfRenderer.ROW_HEIGHT + WishlistPdfRenderer.COVER / 2).toInt()
                val left = (WishlistPdfRenderer.MARGIN + WishlistPdfRenderer.COVER / 2).toInt()
                val right = (WishlistPdfRenderer.PAGE_WIDTH - WishlistPdfRenderer.MARGIN - WishlistPdfRenderer.COVER / 2).toInt()
                bitmap[left, y] to bitmap[right, y]
            }
        }

    /** Mismo color con margen: el PDF puede comprimir un poco las imágenes. */
    private fun near(actual: Int, expected: Int) =
        listOf(Color::red, Color::green, Color::blue).all { channel -> kotlin.math.abs(channel(actual) - channel(expected)) <= TOLERANCE }

    private fun assertSides(left: Int, right: Int, actual: Pair<Int, Int>) {
        val ok = near(actual.first, left) && near(actual.second, right)
        assertEquals("izquierda/derecha", true to "", ok to if (ok) "" else "%08X/%08X".format(actual.first, actual.second))
    }

    private fun pageCount(pdf: File) =
        PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { it.pageCount }

    private fun disc(n: Int, color: Int) = PdfRecord("Disco $n", "Artista", 2000 + n, "5099902987613", cover("c$n", color))

    // RF-15 · Escenario: Exportar en lista
    @Test
    fun inListModeEveryCoverIsOnTheLeft() {
        val pdf = render(listOf(disc(1, red), disc(2, blue), disc(3, red)), PdfLayout.LIST)
        assertEquals(1, pageCount(pdf))
        assertSides(red, Color.WHITE, sides(pdf, 0, 0))
        assertSides(blue, Color.WHITE, sides(pdf, 0, 1))
        assertSides(red, Color.WHITE, sides(pdf, 0, 2))
    }

    // RF-15 · Escenario: Exportar alterna (y sigue alternando en la página siguiente)
    @Test
    fun inAlternateModeCoversSwapSides() {
        val discs = (1..7).map { disc(it, if (it % 2 == 1) red else blue) }
        val pdf = render(discs, PdfLayout.ALTERNATE)
        assertEquals(2, pageCount(pdf))
        assertSides(red, Color.WHITE, sides(pdf, 0, 0))
        assertSides(Color.WHITE, blue, sides(pdf, 0, 1))
        assertSides(red, Color.WHITE, sides(pdf, 0, 2))
        // El 6.º disco abre la segunda página: va a la derecha.
        assertSides(Color.WHITE, blue, sides(pdf, 1, 0))
        assertSides(red, Color.WHITE, sides(pdf, 1, 1))
    }

    // RF-15 · Escenario: Disco sin carátula ni código (sale la etiqueta genérica)
    @Test
    fun aRecordWithoutCoverGetsTheGenericLabel() {
        val pdf = render(listOf(PdfRecord("Sin portada", "Nadie", null, null, coverPath = null)), PdfLayout.LIST)
        val (left, _) = sides(pdf, 0, 0)
        assertEquals(false, near(left, Color.WHITE))
    }
}
