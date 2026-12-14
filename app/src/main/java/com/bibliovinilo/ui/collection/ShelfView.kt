package com.bibliovinilo.ui.collection

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import coil3.compose.AsyncImage
import com.bibliovinilo.R
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.ui.theme.BiblioPalette
import java.io.File
import kotlin.random.Random

/** Parte del ancho de cada hueco que ocupa la funda; el resto es el vinilo que asoma (§5). */
private const val COVER_FRACTION = 0.78f

/** Ancho mínimo de cada disco en la balda: 3 por balda en un móvil, más en tableta. */
val SHELF_SLOT_MIN_WIDTH = 116.dp

/**
 * Una balda (§5): los discos de frente, con el vinilo asomando por la derecha en su color,
 * apoyados en una tabla de madera clara con sombra cálida.
 */
@Composable
fun ShelfRow(
    shelf: Shelf,
    columns: Int,
    onOpen: (CollectionItem) -> Unit,
    onRemove: (CollectionItem) -> Unit,
    modifier: Modifier = Modifier,
    onMoveToLibrary: ((CollectionItem) -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Bottom) {
            shelf.items.forEach { item ->
                ShelfRecord(
                    item = item,
                    onOpen = { onOpen(item) },
                    onRemove = { onRemove(item) },
                    onMoveToLibrary = onMoveToLibrary?.let { move -> { move(item) } },
                    modifier = Modifier.weight(1f),
                )
            }
            // Huecos vacíos al final de la sección: la balda sigue entera, los discos a la izquierda.
            repeat(columns - shelf.items.size) { Box(Modifier.weight(1f)) }
        }
        ShelfPlank()
    }
}

/** Tabla de madera: canto claro arriba, frente algo más oscuro y sombra cálida y difusa debajo. */
@Composable
private fun ShelfPlank() {
    val wood = MaterialTheme.colorScheme.surfaceContainerHigh
    val wall = MaterialTheme.colorScheme.background
    Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Box(
            Modifier.fillMaxWidth().height(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        0f to lerp(wood, BiblioPalette.Cream, 0.35f),
                        0.35f to wood,
                        1f to lerp(wood, BiblioPalette.Walnut, 0.25f),
                    ),
                ),
        )
        Box(
            Modifier.fillMaxWidth().height(10.dp).padding(horizontal = 6.dp)
                .background(Brush.verticalGradient(listOf(lerp(wall, BiblioPalette.Walnut, 0.22f), wall))),
        )
    }
}

/** Funda de frente con el vinilo detrás, asomando por la derecha. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfRecord(
    item: CollectionItem,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMoveToLibrary: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val artist = if (item.isVarious) stringResource(R.string.various_artists) else item.artist
    val description = listOfNotNull(item.title, artist, item.year?.toString()).joinToString(", ")
    val openLabel = stringResource(R.string.collection_open)
    val removeLabel = stringResource(R.string.collection_remove)
    val gotItLabel = stringResource(R.string.collection_got_it)
    Box(
        modifier
            .aspectRatio(1f / COVER_FRACTION)
            .padding(bottom = 2.dp)
            .combinedClickable(onClick = onOpen, onLongClick = { menu = true })
            // Una sola parada para TalkBack: «Título, artista, año», con sus acciones.
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(openLabel) { onOpen(); true }
                customActions = listOfNotNull(
                    onMoveToLibrary?.let { move -> CustomAccessibilityAction(gotItLabel) { move(); true } },
                    CustomAccessibilityAction(removeLabel) { onRemove(); true },
                )
            },
    ) {
        Box(Modifier.fillMaxSize().padding(start = 4.dp, bottom = 2.dp), contentAlignment = Alignment.BottomStart) {
            // El vinilo, un poco más pequeño que la funda y desplazado a la derecha.
            VinylDisc(
                vinyl = item.vinyl,
                seed = item.releaseId.hashCode(),
                pictureModel = item.coverModel(),
                modifier = Modifier
                    .fillMaxHeight(0.94f)
                    .aspectRatio(1f)
                    .align(Alignment.CenterEnd)
                    .offset(x = (-2).dp),
            )
            Cover(item, artist, Modifier.fillMaxHeight().aspectRatio(1f))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (onMoveToLibrary != null) {
                DropdownMenuItem(text = { Text(gotItLabel) }, onClick = { menu = false; onMoveToLibrary() })
            }
            DropdownMenuItem(text = { Text(removeLabel) }, onClick = { menu = false; onRemove() })
        }
    }
}

private fun CollectionItem.coverModel(): Any? = coverPath?.let(::File) ?: thumbUrl

/** La funda; sin imagen, una funda lisa con el título (el disco sigue siendo reconocible). */
@Composable
private fun Cover(item: CollectionItem, artist: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(4.dp)
    val model = item.coverModel()
    Box(
        modifier
            .shadow(6.dp, shape, ambientColor = BiblioPalette.Walnut, spotColor = BiblioPalette.Walnut)
            .clip(shape)
            .background(lerp(BiblioPalette.Wall, BiblioPalette.Oak, 0.45f)),
    ) {
        if (model == null) {
            NoCover(item.title, artist)
        } else {
            var failed by remember(model) { mutableStateOf(false) }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
            if (failed) NoCover(item.title, artist)
        }
    }
}

@Composable
private fun NoCover(title: String, artist: String) {
    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Center) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = BiblioPalette.Ink,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            artist,
            style = MaterialTheme.typography.labelSmall,
            color = BiblioPalette.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * El vinilo en su color real (§5): liso, transparente, marmolado, salpicado o picture disc
 * (con la portada como imagen). Surcos, etiqueta y agujero central.
 */
@Composable
fun VinylDisc(vinyl: VinylColor, seed: Int, pictureModel: Any?, modifier: Modifier = Modifier) {
    val base = vinyl.color()
    Box(modifier) {
        if (vinyl.finish == VinylFinish.PICTURE && pictureModel != null) {
            AsyncImage(
                model = pictureModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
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
                VinylFinish.PICTURE -> if (pictureModel == null) drawCircle(base)
            }
            drawGrooves(base, radius, picture = vinyl.finish == VinylFinish.PICTURE)
            if (vinyl.finish != VinylFinish.PICTURE) {
                drawCircle(LABEL, radius = radius * 0.34f)
            }
            drawCircle(HOLE, radius = radius * 0.04f)
        }
    }
}

private val LABEL = lerp(BiblioPalette.Wall, BiblioPalette.Sun, 0.55f)
private val HOLE = BiblioPalette.Wall

private fun VinylColor.color(): Color = Color(hex.toColorInt())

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
            center = center + Offset(kotlin.math.cos(angle) * distance, kotlin.math.sin(angle) * distance),
        )
    }
}

private const val SPLATTER_DOTS = 18
