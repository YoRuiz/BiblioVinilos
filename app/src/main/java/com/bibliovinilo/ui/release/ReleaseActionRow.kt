package com.bibliovinilo.ui.release

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bibliovinilo.R
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.ui.theme.BiblioPalette

/**
 * Fila de acciones de la ficha (RF-04): solo iconos, sin fondo. Estado A (Biblioteca), B (Wishlist)
 * o C (ninguna lista) a la izquierda y Spotify a la derecha (RF-11). Sigue a [status] al momento:
 * al borrar el disco pasa sola al estado C (RF-08).
 */
@Composable
fun ReleaseActionRow(
    status: ListStatus,
    saving: Boolean,
    openingSpotify: Boolean,
    onAddToLibrary: () -> Unit,
    onAddToWishlist: () -> Unit,
    onRemove: () -> Unit,
    onOpenSpotify: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.testTag(ACTION_ROW), verticalAlignment = Alignment.CenterVertically) {
        AnimatedContent(
            targetState = status,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn())
                    .togetherWith(fadeOut())
            },
            label = "acciones",
        ) { shown ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val library = rememberVectorPainter(Icons.Rounded.LibraryMusic)
                val wishlist = rememberVectorPainter(Icons.Rounded.Favorite)
                val trash = rememberVectorPainter(Icons.Rounded.Delete)
                when (shown) {
                    ListStatus.LIBRARY -> {
                        Indicator(library, stringResource(R.string.release_in_library), MaterialTheme.colorScheme.secondary, ACTION_IN_LIBRARY)
                        Action(trash, stringResource(R.string.release_remove_library), onRemove, !saving, ACTION_REMOVE)
                    }
                    ListStatus.WISHLIST -> {
                        Indicator(wishlist, stringResource(R.string.release_in_wishlist), BiblioPalette.Bubblegum, ACTION_IN_WISHLIST)
                        Action(library, stringResource(R.string.release_add_library), onAddToLibrary, !saving, ACTION_ADD_LIBRARY, plus = true)
                        Action(trash, stringResource(R.string.release_remove_wishlist), onRemove, !saving, ACTION_REMOVE)
                    }
                    ListStatus.NONE -> {
                        Action(library, stringResource(R.string.release_add_library), onAddToLibrary, !saving, ACTION_ADD_LIBRARY, plus = true)
                        Action(wishlist, stringResource(R.string.release_add_wishlist), onAddToWishlist, !saving, ACTION_ADD_WISHLIST, plus = true)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        // Icono oficial en su verde, sin teñir (normas de marca de Spotify, ADR-009).
        Action(
            painterResource(R.drawable.ic_spotify),
            stringResource(if (openingSpotify) R.string.release_spotify_finding else R.string.release_open_spotify),
            onOpenSpotify,
            enabled = !openingSpotify,
            tag = SPOTIFY_BUTTON,
            tint = Color.Unspecified,
        )
    }
}

/** Icono pulsable, gris como los inactivos de la barra inferior salvo [tint]; su nombre, al mantenerlo pulsado. */
@Composable
private fun Action(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    tag: String,
    plus: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Tooltip(label) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.testTag(tag)) {
            Glyph(painter, label, if (enabled) tint else tint.copy(alpha = DISABLED_ALPHA), plus)
        }
    }
}

/** Icono de color que solo dice en qué lista está el disco; no se pulsa. */
@Composable
private fun Indicator(painter: Painter, label: String, tint: Color, tag: String) {
    // La etiqueta va en el nodo del tooltip, que agrupa al icono para el lector de pantalla.
    Tooltip(label, Modifier.testTag(tag)) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Glyph(painter, label, tint, plus = false)
        }
    }
}

/** El icono y, en los de «añadir», un «+» pequeño en la esquina inferior derecha. */
@Composable
private fun Glyph(painter: Painter, label: String, tint: Color, plus: Boolean) {
    Box(Modifier.size(28.dp).semantics { contentDescription = label }) {
        Icon(painter, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).align(Alignment.Center))
        if (plus) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(14.dp)
                    .background(MaterialTheme.colorScheme.background, CircleShape)
                    .padding(1.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Tooltip(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    TooltipBox(
        modifier = modifier,
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content,
    )
}

/**
 * Ensancha el elemento [amount] por cada lado: así el dibujo del primer y el último icono queda
 * alineado con el texto de la ficha, aunque sus botones tengan margen táctil alrededor.
 */
fun Modifier.bleed(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = amount.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra),
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

private const val DISABLED_ALPHA = 0.38f
const val ACTION_ROW = "release_action_row"
const val ACTION_IN_LIBRARY = "action_in_library"
const val ACTION_IN_WISHLIST = "action_in_wishlist"
const val ACTION_ADD_LIBRARY = "action_add_library"
const val ACTION_ADD_WISHLIST = "action_add_wishlist"
const val ACTION_REMOVE = "action_remove"
