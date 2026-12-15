package com.bibliovinilo.ui.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import com.bibliovinilo.ui.theme.BiblioPalette

/** Textura limitada a 1024 px (plan técnico §5). */
private const val MAX_TEXTURE_PX = 1024

/** Imagen guardada, reducida para que el lado mayor no pase de [maxPx]; `null` si no se puede leer. */
fun decodeScaled(path: String, maxPx: Int = MAX_TEXTURE_PX): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxPx) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}

/**
 * Etiqueta genérica para un disco sin portada (RF-10): artista y título sobre el color de la
 * etiqueta, centrados para que quepan en el círculo central del vinilo.
 */
fun genericLabel(title: String, artist: String, sizePx: Int = LABEL_PX): Bitmap {
    val bitmap = createBitmap(sizePx, sizePx)
    val canvas = Canvas(bitmap)
    canvas.drawColor(LABEL_COLOR)
    val width = (sizePx * TEXT_WIDTH_FRACTION).toInt()
    val titleLayout = layout(title, sizePx * 0.11f, Typeface.DEFAULT_BOLD, width, maxLines = 2)
    val artistLayout = layout(artist, sizePx * 0.085f, Typeface.DEFAULT, width, maxLines = 2)
    val gap = sizePx * 0.04f
    val total = titleLayout.height + gap + artistLayout.height
    canvas.save()
    canvas.translate((sizePx - width) / 2f, (sizePx - total) / 2f)
    titleLayout.draw(canvas)
    canvas.translate(0f, titleLayout.height + gap)
    artistLayout.draw(canvas)
    canvas.restore()
    return bitmap
}

private fun layout(text: String, size: Float, typeface: Typeface, width: Int, maxLines: Int): StaticLayout {
    val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        color = BiblioPalette.Ink.toArgb()
        textSize = size
        this.typeface = typeface
    }
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setMaxLines(maxLines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()
}

private const val LABEL_PX = 512

/** El texto ocupa el centro: la etiqueta se recorta en círculo y lleva el agujero en medio. */
private const val TEXT_WIDTH_FRACTION = 0.62f
private val LABEL_COLOR = lerp(BiblioPalette.Wall, BiblioPalette.Sun, 0.55f).toArgb()
