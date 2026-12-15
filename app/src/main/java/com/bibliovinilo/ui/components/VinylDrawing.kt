package com.bibliovinilo.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.toColorInt
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.ui.theme.BiblioPalette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cara del vinilo con su color y acabado: la usan la estantería (§5) y la textura del visor 3D (RF-10).
 *
 * - [picture]: imagen del picture disc; si es `null` y [pictureBelow], ya se ha dibujado debajo.
 * - [label]: imagen para la etiqueta central (recorte de la portada); si no, etiqueta lisa.
 * - [transparentHole]: el agujero central se recorta (textura 3D) en lugar de pintarse del color de la pared.
 */
fun DrawScope.drawVinylFace(
    vinyl: VinylColor,
    seed: Int,
    picture: ImageBitmap? = null,
    label: ImageBitmap? = null,
    pictureBelow: Boolean = false,
    transparentHole: Boolean = false,
) {
    val base = vinyl.baseColor()
    val radius = size.minDimension / 2
    when (vinyl.finish) {
        VinylFinish.SOLID -> drawCircle(base)
        VinylFinish.TRANSLUCENT -> drawCircle(base.copy(alpha = 0.55f))
        VinylFinish.MARBLED -> drawCircle(
            Brush.sweepGradient(
                listOf(base, lerp(base, Color.White, 0.45f), base, lerp(base, Color.Black, 0.25f), base),
                center,
            ),
        )
        VinylFinish.SPLATTER -> {
            drawCircle(base)
            drawSplatter(base, radius, seed)
        }
        VinylFinish.PICTURE -> when {
            picture != null -> drawImageInCircle(picture, radius)
            !pictureBelow -> drawCircle(base)
        }
    }
    drawGrooves(base, radius, picture = vinyl.finish == VinylFinish.PICTURE)
    if (vinyl.finish != VinylFinish.PICTURE) {
        val labelRadius = radius * LABEL_FRACTION
        if (label != null) drawImageInCircle(label, labelRadius) else drawCircle(LABEL, radius = labelRadius)
    }
    if (transparentHole) {
        drawCircle(Color.Black, radius = radius * HOLE_FRACTION, blendMode = BlendMode.Clear)
    } else {
        drawCircle(HOLE, radius = radius * HOLE_FRACTION)
    }
}

/** La cara del vinilo como imagen cuadrada, transparente fuera del disco y en el agujero (textura 3D). */
fun renderVinylFace(
    vinyl: VinylColor,
    seed: Int,
    picture: ImageBitmap?,
    label: ImageBitmap?,
    sizePx: Int = VINYL_TEXTURE_PX,
): ImageBitmap {
    val image = ImageBitmap(sizePx, sizePx)
    val side = sizePx.toFloat()
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side, side)) {
        drawVinylFace(vinyl, seed, picture = picture, label = label, transparentHole = true)
    }
    return image
}

/** Textura limitada a 1024 px (plan técnico §5). */
const val VINYL_TEXTURE_PX = 1024

fun VinylColor.baseColor(): Color = Color(hex.toColorInt())

private const val LABEL_FRACTION = 0.34f
private const val HOLE_FRACTION = 0.04f
private val LABEL = lerp(BiblioPalette.Wall, BiblioPalette.Sun, 0.55f)
private val HOLE = BiblioPalette.Wall

/** Dibuja el centro cuadrado de [image] recortado en un círculo de [radius] alrededor del centro. */
private fun DrawScope.drawImageInCircle(image: ImageBitmap, radius: Float) {
    val circle = Path().apply { addOval(Rect(center, radius)) }
    val side = min(image.width, image.height)
    clipPath(circle) {
        drawImage(
            image,
            srcOffset = IntOffset((image.width - side) / 2, (image.height - side) / 2),
            srcSize = IntSize(side, side),
            dstOffset = IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()),
            dstSize = IntSize((radius * 2).roundToInt(), (radius * 2).roundToInt()),
        )
    }
}

/** Surcos: anillos finos, claros sobre disco oscuro y oscuros sobre disco claro. */
private fun DrawScope.drawGrooves(base: Color, radius: Float, picture: Boolean) {
    val dark = base.luminance() < 0.4f
    val groove = if (dark || picture) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val width = (radius * 0.012f).coerceAtLeast(1f)
    var r = radius * 0.94f
    while (r > radius * 0.40f) {
        drawCircle(groove, radius = r, style = Stroke(width))
        r -= radius * 0.07f
    }
}

/** Salpicado: manchas en colores de contraste, siempre iguales para el mismo disco. */
private fun DrawScope.drawSplatter(base: Color, radius: Float, seed: Int) {
    val random = Random(seed)
    val colors = listOf(BiblioPalette.Cream, BiblioPalette.Ink, lerp(base, Color.White, 0.5f))
    repeat(SPLATTER_DOTS) {
        val angle = random.nextFloat() * 2 * Math.PI.toFloat()
        val distance = radius * (0.38f + random.nextFloat() * 0.55f)
        drawCircle(
            colors[random.nextInt(colors.size)],
            radius = radius * (0.02f + random.nextFloat() * 0.05f),
            center = center + Offset(cos(angle) * distance, sin(angle) * distance),
        )
    }
}

private const val SPLATTER_DOTS = 18
