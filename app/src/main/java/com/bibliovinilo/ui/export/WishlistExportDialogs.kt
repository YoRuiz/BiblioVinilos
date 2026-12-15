package com.bibliovinilo.ui.export

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.bibliovinilo.R
import com.bibliovinilo.data.export.AndroidWishlistExporter
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.ui.collection.ExportStep

/** «Exportar PDF» en la cabecera de la Wishlist (RF-15). */
@Composable
fun ExportButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier, colors = inkButton()) {
        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.export_pdf), modifier = Modifier.padding(start = 6.dp))
    }
}

/** Diálogos de la exportación: elegir, esperar, aviso de carátulas y abrir el menú de compartir. */
@Composable
fun WishlistExportDialogs(
    step: ExportStep,
    layout: PdfLayout,
    onLayoutChange: (PdfLayout) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onAcceptNotice: () -> Unit,
    onCancel: () -> Unit,
    onShareLaunched: () -> Unit,
) {
    when (step) {
        ExportStep.Hidden -> Unit
        ExportStep.Choosing -> ChooseDialog(layout, onLayoutChange, onSave, onShare, onCancel)
        ExportStep.Working -> WorkingDialog()
        ExportStep.ShareNotice -> AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(R.string.export_notice_title)) },
            text = { Text(stringResource(R.string.export_notice_text)) },
            confirmButton = {
                TextButton(onClick = onAcceptNotice, colors = inkButton()) {
                    Text(stringResource(R.string.export_notice_accept), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancel, colors = inkButton()) { Text(stringResource(R.string.export_cancel)) }
            },
        )
        is ExportStep.Share -> ShareEffect(step.uri, onShareLaunched)
    }
}

@Composable
private fun ChooseDialog(
    layout: PdfLayout,
    onLayoutChange: (PdfLayout) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.export_title)) },
        text = {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LayoutOption(PdfLayout.LIST, R.string.export_layout_list, R.string.export_layout_list_hint, layout, onLayoutChange)
                LayoutOption(PdfLayout.ALTERNATE, R.string.export_layout_alternate, R.string.export_layout_alternate_hint, layout, onLayoutChange)
            }
        },
        // Tinta sobre Roble: el Coral por defecto no llega a AA (RNF-06).
        confirmButton = {
            Row {
                TextButton(onClick = onShare, colors = inkButton()) { Text(stringResource(R.string.export_share)) }
                TextButton(onClick = onSave, colors = inkButton()) {
                    Text(stringResource(R.string.export_save), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, colors = inkButton()) { Text(stringResource(R.string.export_cancel)) }
        },
    )
}

@Composable
private fun LayoutOption(value: PdfLayout, label: Int, hint: Int, selected: PdfLayout, onSelect: (PdfLayout) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .selectable(selected = value == selected, onClick = { onSelect(value) }, role = Role.RadioButton)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = value == selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.onSurface),
        )
        Column(Modifier.padding(start = 12.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WorkingDialog() {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {},
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.export_working))
            }
        },
    )
}

/** Abre el menú de compartir de Android con el PDF, una sola vez. */
@Composable
private fun ShareEffect(uri: String, onShareLaunched: () -> Unit) {
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.export_share_title)
    LaunchedEffect(uri) {
        val send = Intent(Intent.ACTION_SEND)
            .setType(AndroidWishlistExporter.PDF_MIME)
            .putExtra(Intent.EXTRA_STREAM, uri.toUri())
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(Intent.createChooser(send, chooserTitle))
        } catch (@Suppress("SwallowedException") e: ActivityNotFoundException) {
            // Sin apps que acepten PDF: no hay nada que abrir.
        }
        onShareLaunched()
    }
}

@Composable
private fun inkButton() = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
