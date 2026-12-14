package com.bibliovinilo.ui.scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bibliovinilo.R
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle
import com.bibliovinilo.ui.theme.BiblioPalette

/** Qué ve el usuario cuando el escáner no puede usar la cámara (RF-01). */
enum class CameraAccess {
    /** Primera vez: se explica para qué se pide el permiso antes del diálogo del sistema. */
    Rationale,

    /** Permiso denegado: mensaje, acceso a Ajustes y búsqueda manual. */
    Denied,

    /** El dispositivo no tiene cámara. */
    NoCamera,
}

@Composable
fun CameraAccessContent(
    access: CameraAccess,
    canAskAgain: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onManualSearch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, title, body) = when (access) {
        CameraAccess.Rationale -> Triple(Icons.Rounded.CameraAlt, R.string.scanner_permission_title, R.string.scanner_permission_body)
        CameraAccess.Denied -> Triple(Icons.Rounded.NoPhotography, R.string.scanner_denied_title, R.string.scanner_denied_body)
        CameraAccess.NoCamera -> Triple(Icons.Rounded.NoPhotography, R.string.scanner_no_camera_title, R.string.scanner_no_camera_body)
    }
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
        CloseButton(onClose, Modifier.align(Alignment.TopStart).padding(8.dp), onCamera = false)
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape).padding(20.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text(
                stringResource(title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            when (access) {
                CameraAccess.Rationale ->
                    PillButton(stringResource(R.string.scanner_permission_allow), onAllow, icon = Icons.Rounded.CameraAlt)
                CameraAccess.Denied -> {
                    if (canAskAgain) {
                        PillButton(stringResource(R.string.scanner_ask_again), onAllow, icon = Icons.Rounded.CameraAlt)
                    }
                    PillButton(
                        stringResource(R.string.scanner_open_settings),
                        onOpenSettings,
                        style = if (canAskAgain) PillButtonStyle.Outlined else PillButtonStyle.Primary,
                        icon = Icons.Rounded.Settings,
                    )
                }
                CameraAccess.NoCamera -> Unit
            }
            PillButton(
                stringResource(R.string.scanner_manual_search),
                onManualSearch,
                style = if (access == CameraAccess.NoCamera) PillButtonStyle.Primary else PillButtonStyle.Tonal,
                icon = Icons.Rounded.Search,
            )
        }
    }
}

/** Capa sobre la cámara: marco del visor, indicación, linterna y cerrar. */
@Composable
fun ScannerOverlay(
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        ViewfinderFrame(Modifier.align(Alignment.Center).fillMaxWidth(0.8f).aspectRatio(1.8f))
        Row(
            Modifier.fillMaxWidth().safeDrawingPadding().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CloseButton(onClose, onCamera = true)
            if (torchAvailable) {
                FilledIconButton(
                    onClick = onToggleTorch,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (torchOn) BiblioPalette.Sun else BiblioPalette.Ink.copy(alpha = 0.6f),
                        contentColor = if (torchOn) BiblioPalette.Ink else BiblioPalette.Cream,
                    ),
                ) {
                    Icon(
                        if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = stringResource(if (torchOn) R.string.scanner_torch_off else R.string.scanner_torch_on),
                    )
                }
            }
        }
        Text(
            stringResource(R.string.scanner_hint),
            style = MaterialTheme.typography.titleMedium,
            color = BiblioPalette.Cream,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 48.dp)
                .background(BiblioPalette.Ink.copy(alpha = 0.6f), MaterialTheme.shapes.extraLarge)
                .padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun CloseButton(onClose: () -> Unit, modifier: Modifier = Modifier, onCamera: Boolean) {
    FilledIconButton(
        onClick = onClose,
        modifier = modifier,
        colors = if (onCamera) {
            IconButtonDefaults.filledIconButtonColors(
                containerColor = BiblioPalette.Ink.copy(alpha = 0.6f),
                contentColor = BiblioPalette.Cream,
            )
        } else {
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        },
    ) {
        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.scanner_close))
    }
}

/** Esquinas redondeadas en Sol: el único acento sobre la imagen de la cámara. */
@Composable
private fun ViewfinderFrame(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 4.dp.toPx()
        val arm = size.minDimension * 0.22f
        val radius = CornerRadius(16.dp.toPx())
        val color = BiblioPalette.Sun
        // Marco completo muy tenue y esquinas marcadas.
        drawRoundRect(color.copy(alpha = 0.25f), cornerRadius = radius, style = Stroke(stroke / 2))
        val corners = listOf(
            Offset(0f, 0f) to Offset(1f, 1f),
            Offset(size.width, 0f) to Offset(-1f, 1f),
            Offset(0f, size.height) to Offset(1f, -1f),
            Offset(size.width, size.height) to Offset(-1f, -1f),
        )
        for ((corner, dir) in corners) {
            drawLine(color, corner, corner + Offset(arm * dir.x, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, corner, corner + Offset(0f, arm * dir.y), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
