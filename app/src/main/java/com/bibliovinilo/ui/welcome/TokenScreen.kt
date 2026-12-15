package com.bibliovinilo.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.R
import com.bibliovinilo.data.auth.TokenCheck
import com.bibliovinilo.ui.components.BiblioLogo
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.theme.BiblioPalette

/** Página de Discogs donde se genera el token (RF-14). */
const val DISCOGS_DEVELOPERS_URL = "https://www.discogs.com/settings/developers"

/** Campo del token, para las pruebas de pantalla. */
const val TOKEN_FIELD = "token_field"

/**
 * RF-14: bienvenida del primer uso ([firstUse]) o cambio del token cuando Discogs lo rechaza.
 * [onDone] se llama cuando el token se ha comprobado y guardado.
 */
@Composable
fun TokenScreen(
    firstUse: Boolean,
    onDone: () -> Unit,
    onBack: () -> Unit = {},
    viewModel: TokenViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    TokenContent(
        firstUse = firstUse,
        state = state,
        onTokenChange = viewModel::onTokenChange,
        onSubmit = viewModel::submit,
        onBack = onBack,
    )
}

@Composable
fun TokenContent(
    firstUse: Boolean,
    state: TokenFormState,
    onTokenChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (firstUse) {
            BiblioLogo(Modifier.padding(top = 16.dp))
        } else {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.token_back))
            }
        }
        Text(
            stringResource(if (firstUse) R.string.token_welcome_title else R.string.token_change_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(if (firstUse) R.string.token_welcome_intro else R.string.token_change_intro),
            style = MaterialTheme.typography.bodyLarge,
        )

        Steps()
        TextButton(
            onClick = { uriHandler.openUri(DISCOGS_DEVELOPERS_URL) },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            Text(stringResource(R.string.token_open_discogs), fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(8.dp))
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        }

        OutlinedTextField(
            value = state.token,
            onValueChange = onTokenChange,
            label = { Text(stringResource(R.string.token_field)) },
            singleLine = true,
            enabled = !state.checking,
            isError = state.error != null,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(if (visible) R.string.token_hide else R.string.token_show),
                    )
                }
            },
            shape = MaterialTheme.shapes.large,
            colors = OutlinedTextFieldDefaults.colors(errorLabelColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth().testTag(TOKEN_FIELD),
        )
        state.error?.let { error ->
            // Texto en Tinta: el Coral de error sobre la pared no llega a AA (RNF-06); el icono lo marca.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(stringResource(error.messageRes()), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            if (state.checking) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Text(stringResource(R.string.token_checking), style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                PillButton(
                    text = stringResource(if (firstUse) R.string.token_start else R.string.token_save),
                    onClick = onSubmit,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp).padding(top = 2.dp))
            Text(
                stringResource(R.string.token_privacy),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Los cuatro pasos para conseguir el token (RF-14). */
@Composable
private fun Steps() {
    val steps = listOf(R.string.token_step_1, R.string.token_step_2, R.string.token_step_3, R.string.token_step_4)
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        steps.forEachIndexed { index, res ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(28.dp).background(BiblioPalette.Sun, CircleShape).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelLarge, color = BiblioPalette.Ink)
                }
                Text(
                    stringResource(R.string.token_step_number, index + 1, stringResource(res)),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun TokenCheck.messageRes(): Int = when (this) {
    TokenCheck.INVALID -> R.string.token_error_invalid
    TokenCheck.NO_CONNECTION -> R.string.token_error_offline
    TokenCheck.UNAVAILABLE, TokenCheck.VALID -> R.string.token_error_unavailable
}

/** RF-14: Buscar avisa cuando Discogs ha rechazado el token guardado. */
@Composable
fun TokenRejectedBanner(onFix: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.large)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.token_rejected),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onFix,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
        ) { Text(stringResource(R.string.token_rejected_fix), fontWeight = FontWeight.Bold) }
    }
}
