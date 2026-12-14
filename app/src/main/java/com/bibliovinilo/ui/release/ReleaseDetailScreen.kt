package com.bibliovinilo.ui.release

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.bibliovinilo.R
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.extractParticularities
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.search.messageRes
import com.bibliovinilo.ui.theme.BiblioPalette

/**
 * Ficha provisional de una edición: portada, título, artista, datos de la edición y
 * particularidades. La ficha completa de RF-04 (canciones, créditos, galería, enlace a la
 * fuente, añadir a las listas) llega con T-40/T-41.
 */
@Composable
fun ReleaseDetailScreen(onBack: () -> Unit, viewModel: ReleaseDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        when (val current = state) {
            ReleaseDetailState.Loading -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary) }
            is ReleaseDetailState.Failed -> EmptyState(
                message = stringResource(current.reason.messageRes()),
                labelColor = BiblioPalette.Coral,
                action = { PillButton(stringResource(R.string.action_retry), viewModel::retry, icon = Icons.Rounded.Refresh) },
            )
            is ReleaseDetailState.Loaded -> ReleaseSummaryContent(current.detail)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReleaseSummaryContent(detail: ReleaseDetail, modifier: Modifier = Modifier) {
    val cover = detail.images.firstOrNull { it.type == "primary" } ?: detail.images.firstOrNull()
    val particularities = extractParticularities(detail.formats, detail.notes)
    val labels = detail.labels.joinToString(" · ") { listOfNotNull(it.name, it.catalogNumber).joinToString(" ") }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = cover?.url,
            contentDescription = stringResource(R.string.release_cover, detail.title),
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            error = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            fallback = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.extraLarge),
        )
        Text(detail.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        Text(detail.artistDisplay, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            listOfNotNull(detail.country, detail.year?.toString()).joinToString(" · "),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (labels.isNotEmpty()) Text(labels, style = MaterialTheme.typography.bodyMedium)
        if (particularities.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                particularities.forEach { text ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}
