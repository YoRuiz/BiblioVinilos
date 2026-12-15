package com.bibliovinilo.data.export

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.domain.export.PdfRecord
import com.bibliovinilo.domain.export.WishlistPdf
import com.bibliovinilo.domain.export.WishlistPdfExporter
import com.bibliovinilo.ui.export.WishlistPdfRenderer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Guarda el PDF en Descargas con MediaStore (sin permisos desde Android 10) o lo deja en la
 * caché para compartirlo con un FileProvider (RF-15, ADR-008).
 */
@Singleton
class AndroidWishlistExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val renderer: WishlistPdfRenderer,
    private val clock: Clock,
) : WishlistPdfExporter {

    private fun today(): LocalDate = LocalDate.now(clock.withZone(ZoneId.systemDefault()))

    override suspend fun save(records: List<PdfRecord>, layout: PdfLayout): String = withContext(Dispatchers.IO) {
        val date = today()
        val name = WishlistPdf.fileName(date.toString())
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, PDF_MIME)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("No se puede crear el archivo en Descargas")
        try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("No se puede escribir en Descargas")
            out.use { renderer.render(records, layout, date, it) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            // Sin archivos a medias en Descargas.
            resolver.delete(uri, null, null)
            throw e
        }
        // Si ya había uno con ese nombre, Android le añade un número: se devuelve el definitivo.
        resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: name
    }

    override suspend fun prepareShare(records: List<PdfRecord>, layout: PdfLayout): String = withContext(Dispatchers.IO) {
        val date = today()
        // Solo se conserva el último PDF compartido.
        val dir = File(context.cacheDir, SHARE_DIR).apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        val file = File(dir, WishlistPdf.fileName(date.toString()))
        file.outputStream().use { renderer.render(records, layout, date, it) }
        FileProvider.getUriForFile(context, authority(context), file).toString()
    }

    companion object {
        const val PDF_MIME = "application/pdf"
        private const val SHARE_DIR = "exports"

        /** Autoridad del FileProvider declarado en el manifiesto. */
        fun authority(context: Context) = "${context.packageName}.files"
    }
}
