package com.bibliovinilo.ui.viewer

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.min
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.ui.components.drawVinylFace
import com.bibliovinilo.ui.theme.BiblioPalette

/**
 * El disco en 2D, con las mismas proporciones que la escena 3D: la funda con la portada y el
 * vinilo por la derecha. Se ve mientras arranca el 3D y, si el móvil no puede con él, en su lugar
 * (RF-10, RNF-04). [pulledOut] va de 0 (vinilo dentro de la funda) a 1 (fuera), como en la escena.
 * Con [discs] > 1 salen todos, escalonados como en la escena (T-64).
 */
@Composable
fun VinylFlat(
    cover: Bitmap?,
    label: Bitmap?,
    vinyl: VinylColor,
    seed: Int,
    pulledOut: Float,
    modifier: Modifier = Modifier,
    discs: Int = 1,
) {
    val shown = discs.coerceIn(1, MAX_DISCS_SHOWN)
    val width = groupWidth(shown)
    val coverImage = remember(cover) { cover?.asImageBitmap() }
    val labelImage = remember(label) { label?.asImageBitmap() }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // Metros de la escena → dp: el conjunto ocupa casi todo el ancho (o el alto, si es menor).
        val unit = min(maxWidth * FILL / width, maxHeight * FILL / SLEEVE)
        Box(Modifier.size(width = unit * width, height = unit * SLEEVE)) {
            // Del de detrás al de delante, para que el de delante tape a los demás.
            for (index in shown - 1 downTo 0) Canvas(
                Modifier.align(Alignment.CenterStart)
                    .offset(x = unit * (SLEEVE / 2 + discX(index) * pulledOut - DISC_RADIUS))
                    .size(unit * DISC_RADIUS * 2)
                    .testTag(FLAT_DISC),
            ) {
                drawVinylFace(
                    vinyl,
                    seed,
                    picture = coverImage?.takeIf { vinyl.finish == VinylFinish.PICTURE },
                    label = labelImage,
                )
            }
            val sleeve = Modifier.align(Alignment.CenterStart).size(unit * SLEEVE)
            if (coverImage != null) {
                Image(coverImage, contentDescription = null, contentScale = ContentScale.Crop, modifier = sleeve)
            } else {
                Box(sleeve.background(BiblioPalette.Oak))
            }
        }
    }
}

private const val FILL = 0.88f

/** Cada disco dibujado, para las pruebas. */
const val FLAT_DISC = "vinyl_flat_disc"
