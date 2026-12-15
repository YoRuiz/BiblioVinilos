package com.bibliovinilo.ui.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.bibliovinilo.R
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.domain.export.PdfRecord
import com.bibliovinilo.domain.export.WishlistPdf
import com.bibliovinilo.ui.theme.BiblioPalette
import com.bibliovinilo.ui.viewer.decodeScaled
import com.bibliovinilo.ui.viewer.genericLabel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/**
 * Dibuja el PDF de la Wishlist (RF-15, ADR-008) con el generador de Android, en A4 y en puntos
 * (1/72"). Fondo blanco, pensado para imprimir; los fondos a elegir llegarán más adelante.
 */
class WishlistPdfRenderer @Inject constructor(@ApplicationContext private val context: Context) {

    private val regular: Typeface = ResourcesCompat.getFont(context, R.font.dm_sans) ?: Typeface.DEFAULT
    private val bold: Typeface = Typeface.create(regular, BOLD_WEIGHT, false)

    fun render(records: List<PdfRecord>, layout: PdfLayout, date: LocalDate, out: OutputStream) {
        val document = PdfDocument()
        try {
            val various = context.getString(R.string.various_artists)
            val pages = WishlistPdf.pages(records.map { if (it.isVarious) it.copy(artist = various) else it })
            pages.forEachIndexed { pageIndex, pageRecords ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create())
                val canvas = page.canvas
                header(canvas, date, records.size)
                pageRecords.forEachIndexed { row, record ->
                    val index = pageIndex * WishlistPdf.RECORDS_PER_PAGE + row
                    record(canvas, record, top = CONTENT_TOP + row * ROW_HEIGHT, coverLeft = WishlistPdf.coverOnLeft(index, layout))
                }
                footer(canvas, pageIndex + 1, pages.size)
                document.finishPage(page)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    private fun header(canvas: Canvas, date: LocalDate, count: Int) {
        canvas.drawText(context.getString(R.string.export_pdf_title), MARGIN, MARGIN + TITLE_SIZE, paint(bold, TITLE_SIZE, INK))
        val day = date.format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", SPANISH))
        val discs = context.resources.getQuantityString(R.plurals.collection_count, count, count)
        canvas.drawText("$day · $discs", MARGIN, MARGIN + TITLE_SIZE + SUBTITLE_GAP, paint(regular, SMALL_SIZE, MUTED))
        canvas.drawRect(MARGIN, RULE_Y, PAGE_WIDTH - MARGIN, RULE_Y + RULE_HEIGHT, Paint().apply { color = SAGE })
    }

    private fun footer(canvas: Canvas, page: Int, pages: Int) {
        val y = PAGE_HEIGHT - MARGIN + FOOTER_SIZE
        val small = paint(regular, FOOTER_SIZE, MUTED)
        canvas.drawText("$page / $pages", MARGIN, y, small)
        // Atribución exigida por Discogs, con su texto exacto en inglés (ADR-005).
        small.textAlign = Paint.Align.RIGHT
        canvas.drawText("Data provided by Discogs", PAGE_WIDTH - MARGIN, y, small)
    }

    private fun record(canvas: Canvas, record: PdfRecord, top: Float, coverLeft: Boolean) {
        val coverX = if (coverLeft) MARGIN else PAGE_WIDTH - MARGIN - COVER
        cover(canvas, record, RectF(coverX, top, coverX + COVER, top + COVER))

        val textWidth = (PAGE_WIDTH - 2 * MARGIN - COVER - TEXT_GAP).toInt()
        val textX = if (coverLeft) MARGIN + COVER + TEXT_GAP else MARGIN
        // Junto a una carátula de la derecha, el texto se arrima a ella.
        val align = if (coverLeft) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE
        val lines = WishlistPdf.lines(record)
        val blocks = listOf(text(lines.first(), paint(bold, NAME_SIZE, INK), textWidth, align, NAME_MAX_LINES)) +
            lines.drop(1).map { text(it, paint(regular, DATA_SIZE, MUTED), textWidth, align, 1) }
        val height = blocks.sumOf { it.height } + LINE_GAP * (blocks.size - 1)
        canvas.save()
        canvas.translate(textX, top + (COVER - height) / 2)
        blocks.forEach {
            it.draw(canvas)
            canvas.translate(0f, it.height + LINE_GAP)
        }
        canvas.restore()
    }

    /** La portada guardada, recortada en cuadrado; sin ella, la etiqueta genérica (RF-10). */
    private fun cover(canvas: Canvas, record: PdfRecord, target: RectF) {
        val bitmap = record.coverPath?.let { decodeScaled(it, COVER_PX) }
            ?: genericLabel(record.title, record.artist, COVER_PX)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(target, CORNER, CORNER, Path.Direction.CW) })
        canvas.drawBitmap(bitmap, centerSquare(bitmap), target, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        bitmap.recycle()
    }

    private fun centerSquare(bitmap: Bitmap): Rect {
        val side = minOf(bitmap.width, bitmap.height)
        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        return Rect(left, top, left + side, top + side)
    }

    private fun text(value: String, paint: TextPaint, width: Int, align: Layout.Alignment, maxLines: Int): StaticLayout =
        StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
            .setAlignment(align)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    private fun paint(typeface: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = size
        this.color = color
    }

    companion object {
        /** A4 en puntos. */
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val COVER = 110f

        /** Arriba de la primera fila de discos. */
        const val CONTENT_TOP = 112f
        const val ROW_HEIGHT = 128f

        private const val COVER_PX = 440
        private const val CORNER = 6f
        private const val TEXT_GAP = 20f
        private const val LINE_GAP = 4f
        private const val TITLE_SIZE = 24f
        private const val SUBTITLE_GAP = 22f
        private const val SMALL_SIZE = 11f
        private const val FOOTER_SIZE = 9f
        private const val NAME_SIZE = 14f
        private const val NAME_MAX_LINES = 3
        private const val DATA_SIZE = 12f
        private const val RULE_Y = 94f
        private const val RULE_HEIGHT = 1.5f
        private const val BOLD_WEIGHT = 700
        private val SPANISH = Locale.forLanguageTag("es-ES")
        private val INK = BiblioPalette.Ink.toArgb()
        private val SAGE = BiblioPalette.Sage.toArgb()

        /** Tinta suavizada para los datos secundarios; sigue por encima de AA sobre blanco. */
        private const val MUTED = 0xFF5A534C.toInt()
    }
}
