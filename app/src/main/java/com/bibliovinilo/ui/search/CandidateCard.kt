package com.bibliovinilo.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import coil3.compose.AsyncImage
import com.bibliovinilo.R

/**
 * Tarjeta de una edición candidata (RF-02, RF-03): miniatura, título, artista, datos de la
 * edición y particularidades destacadas. Con [onOtherEditions], enlace a las demás ediciones
 * de la misma obra.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CandidateCard(
    candidate: EditionCandidate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOtherEditions: (() -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AsyncImage(
                    model = candidate.thumbUrl,
                    contentDescription = null,
                    placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
                    error = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
                    fallback = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(80.dp).clip(MaterialTheme.shapes.medium),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(candidate.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (candidate.artist.isNotBlank()) {
                        Text(
                            candidate.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (candidate.details.isNotEmpty()) {
                        Text(candidate.details, style = MaterialTheme.typography.bodySmall)
                    }
                    if (candidate.highlights.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidate.highlights.forEachIndexed { index, text ->
                                HighlightChip(text, dotHex = candidate.vinylHex.takeIf { index == 0 })
                            }
                        }
                    }
                }
            }
            if (onOtherEditions != null) {
                TextButton(onClick = onOtherEditions, modifier = Modifier.align(Alignment.End)) {
                    Icon(Icons.AutoMirrored.Rounded.LibraryBooks, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.search_other_editions), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/** Píldora de particularidad; la primera lleva una marca con el color real del vinilo. */
@Composable
private fun HighlightChip(text: String, dotHex: String?) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            dotHex?.let { hex ->
                Box(
                    Modifier.size(10.dp).clip(CircleShape)
                        .background(Color(hex.toColorInt()))
                        .border(1.dp, MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f), CircleShape),
                )
                Spacer(Modifier.size(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}
