package com.bibliovinilo.ui.viewer

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.R
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Zona del visor, para las pruebas de pantalla. */
const val VINYL_VIEWER = "vinyl_viewer"

/** RF-10 / T-61: el disco guardado en 3D, a pantalla completa. */
@Composable
fun VinylViewerScreen(onBack: () -> Unit, viewModel: VinylViewerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        ViewerState.Loading -> Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary) }
        ViewerState.NotSaved -> EmptyState(
            message = stringResource(R.string.viewer_not_saved),
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            action = { PillButton(stringResource(R.string.action_back), onBack, style = PillButtonStyle.Outlined) },
        )
        is ViewerState.Ready -> {
            val images by produceState(ViewerImages(), current.disc) {
                value = withContext(Dispatchers.IO) { ViewerImages.load(current.disc) }
            }
            VinylViewerContent(disc = current.disc, onBack = onBack) { modifier ->
                VinylViewer(cover = images.cover, label = images.label, vinyl = current.disc.vinyl, seed = current.disc.seed, modifier = modifier)
            }
        }
    }
}

/** Portada y etiqueta leídas del móvil (RF-10: sin conexión). */
data class ViewerImages(val cover: Bitmap? = null, val label: Bitmap? = null) {
    companion object {
        /** Etiqueta: su imagen si la hay; si no, la portada; si tampoco, la genérica con artista y título. */
        fun load(disc: ViewerDisc): ViewerImages {
            val cover = disc.coverPath?.let(::decodeScaled)
            val label = disc.labelPath?.let(::decodeScaled) ?: cover ?: genericLabel(disc.title, disc.artist)
            return ViewerImages(cover, label)
        }
    }
}

/** Visor con el título y el artista encima y una pista de los gestos debajo. [viewer] dibuja la escena. */
@Composable
fun VinylViewerContent(
    disc: ViewerDisc,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewer: @Composable (Modifier) -> Unit,
) {
    val description = stringResource(R.string.viewer_description, disc.title, disc.artist)
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        viewer(Modifier.fillMaxSize().testTag(VINYL_VIEWER).semantics { contentDescription = description })
        Row(
            Modifier.fillMaxWidth().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Column(Modifier.weight(1f).padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    disc.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    disc.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            stringResource(R.string.viewer_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp),
        )
    }
}
