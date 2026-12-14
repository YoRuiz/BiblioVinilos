package com.bibliovinilo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bibliovinilo.ui.theme.BiblioPalette

/**
 * Estado vacío ilustrado y con tono amable (especificación §5):
 * un vinilo con etiqueta en un color de acento y un par de hojas.
 */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.primary,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VinylWithLeaves(labelColor = labelColor, modifier = Modifier.size(160.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        action?.invoke()
    }
}

/** Ilustración decorativa (sin descripción para TalkBack: el texto ya lo explica). */
@Composable
private fun VinylWithLeaves(labelColor: Color, modifier: Modifier = Modifier) {
    val leaf = MaterialTheme.colorScheme.secondary
    Canvas(modifier) {
        drawLeaf(leaf, pivot = Offset(size.width * 0.18f, size.height * 0.92f), angle = -35f)
        drawLeaf(leaf, pivot = Offset(size.width * 0.12f, size.height * 0.92f), angle = -70f)
        drawVinyl(labelColor)
    }
}

private fun DrawScope.drawVinyl(labelColor: Color) {
    val radius = size.minDimension * 0.40f
    val center = Offset(size.width * 0.56f, size.height * 0.46f)
    drawCircle(BiblioPalette.Ink, radius, center)
    // Canto claro: separa el disco del fondo en el tema oscuro (nogal).
    drawCircle(Color.White.copy(alpha = 0.22f), radius, center, style = Stroke(width = 2.dp.toPx()))
    listOf(0.88f, 0.76f, 0.64f, 0.52f).forEach { r ->
        drawCircle(
            color = Color.White.copy(alpha = 0.10f),
            radius = radius * r,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
    drawCircle(labelColor, radius * 0.34f, center)
    drawCircle(BiblioPalette.Wall, radius * 0.05f, center)
}

private fun DrawScope.drawLeaf(color: Color, pivot: Offset, angle: Float) {
    val length = size.minDimension * 0.42f
    val width = length * 0.36f
    rotate(degrees = angle, pivot = pivot) {
        val path = Path().apply {
            moveTo(pivot.x, pivot.y)
            quadraticTo(pivot.x + width, pivot.y - length / 2, pivot.x, pivot.y - length)
            quadraticTo(pivot.x - width, pivot.y - length / 2, pivot.x, pivot.y)
            close()
        }
        drawPath(path, color)
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = pivot,
            end = Offset(pivot.x, pivot.y - length * 0.85f),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

