package com.bibliovinilo.data.export

import android.content.Context
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.domain.export.PdfRecord
import com.bibliovinilo.ui.export.WishlistPdfRenderer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** T-72 / RF-15: guardar en Descargas y preparar el PDF para compartir. */
@RunWith(AndroidJUnit4::class)
class AndroidWishlistExporterTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val exporter = AndroidWishlistExporter(
        context,
        WishlistPdfRenderer(context),
        Clock.fixed(Instant.parse("2026-12-15T12:00:00Z"), ZoneOffset.UTC),
    )
    private val records = listOf(PdfRecord("Folklore", "Taylor Swift", 2020, "0602435000000", coverPath = null))
    private val saved = mutableListOf<String>()

    @After
    fun tearDown() {
        // Borra de Descargas solo lo que ha creado esta prueba.
        saved.forEach { name ->
            context.contentResolver.delete(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(name),
            )
        }
    }

    private fun pdfInDownloads(name: String): Long? = context.contentResolver.query(
        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
        arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.SIZE),
        "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
        arrayOf(name),
        null,
    )?.use { if (it.moveToFirst()) it.getLong(1) else null }

    // RF-15 · Escenario: Guardar en el móvil (en Descargas, con su nombre)
    @Test
    fun savingPutsThePdfInDownloads() = runBlocking {
        val name = exporter.save(records, PdfLayout.LIST)
        saved += name
        assertTrue(name, name.startsWith("wishlist-2026-12-15") && name.endsWith(".pdf"))
        val size = pdfInDownloads(name)
        assertTrue("tamaño $size", (size ?: 0) > 0)

        // Un segundo PDF el mismo día no pisa al primero.
        val second = exporter.save(records, PdfLayout.ALTERNATE)
        saved += second
        assertTrue(second != name)
    }

    // RF-15 · Escenario: Compartir (otra app puede leerlo por su content://)
    @Test
    fun sharingGivesAContentUriThatOpensAsAPdf() = runBlocking {
        val uri = exporter.prepareShare(records, PdfLayout.LIST)
        assertEquals("content", uri.toUri().scheme)
        assertEquals("${context.packageName}.files", uri.toUri().authority)
        val header = context.contentResolver.openInputStream(uri.toUri())?.use { String(it.readNBytes(5)) }
        assertEquals("%PDF-", header)
    }
}
