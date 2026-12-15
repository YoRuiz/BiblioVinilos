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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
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

/** Zona del visor 3D y del disco en 2D, para las pruebas de pantalla. */
const val VINYL_VIEWER = "vinyl_viewer"
const val VINYL_FLAT = "vinyl_flat"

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
            VinylViewerContent(
                disc = current.disc,
                cover = images.cover,
                label = images.label,
                supports3d = current.supports3d,
                onBack = onBack,
            ) { modifier, onShown ->
                VinylViewer(
                    cover = images.cover,
                    label = images.label,
                    vinyl = current.disc.vinyl,
                    seed = current.disc.seed,
                    modifier = modifier,
                    discs = current.disc.discs,
                    onReady = onShown,
                )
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

/**
 * Visor con el título y el artista encima y una pista debajo. [viewer] dibuja la escena 3D y
 * llama a `onShown` cuando ya ha pintado.
 *
 * Carga diferida (T-63, RNF-04): el disco sale primero en 2D, al instante; el 3D se crea un
 * fotograma después y sustituye a la 2D con un fundido cuando pinta su primer fotograma. Si no
 * llega a pintar, la 2D se queda; si el móvil no puede con el 3D ([supports3d] falso), solo hay 2D.
 */
@Composable
fun VinylViewerContent(
    disc: ViewerDisc,
    cover: Bitmap?,
    label: Bitmap?,
    supports3d: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewer: @Composable (modifier: Modifier, onShown: () -> Unit) -> Unit,
) {
    val description = stringResource(R.string.viewer_description, disc.title, disc.artist)
    var started by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    if (supports3d) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            started = true
        }
    }
    // Con 3D, la 2D tiene el vinilo dentro, como empieza la escena; sin 3D, la 2D lo saca ella.
    val flatPullOut = rememberPullOut(key = disc.vinyl to disc.seed)
    val viewerAlpha by animateFloatAsState(if (shown) 1f else 0f, label = "viewer")
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).semantics { contentDescription = description }) {
        if (viewerAlpha < 1f) {
            VinylFlat(
                cover,
                label,
                disc.vinyl,
                disc.seed,
                pulledOut = if (supports3d) 0f else flatPullOut.value,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 1f - viewerAlpha }.testTag(VINYL_FLAT),
                discs = disc.discs,
            )
        }
        if (started) {
            viewer(Modifier.fillMaxSize().graphicsLayer { alpha = viewerAlpha }.testTag(VINYL_VIEWER)) { shown = true }
        }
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
            stringResource(if (supports3d) R.string.viewer_hint else R.string.viewer_2d_only),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(24.dp),
        )
    }
}
