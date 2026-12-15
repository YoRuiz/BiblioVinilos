package com.bibliovinilo.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.R
import com.bibliovinilo.domain.TokenStatus
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import com.bibliovinilo.ui.components.BiblioLogo
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle

@Composable
fun SettingsScreen(onChangeToken: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let {
        SettingsContent(
            state = it,
            onSortChange = viewModel::onSortChange,
            onViewChange = viewModel::onViewChange,
            onChangeToken = onChangeToken,
        )
    }
}

/** Etiqueta de la lista para las pruebas de pantalla. */
const val SETTINGS_LIST = "settings_list"

/** Ajustes (RF-13): orden y vista por defecto, token de Discogs y Acerca de. */
@Composable
fun SettingsContent(
    state: SettingsState,
    onSortChange: (CollectionSort) -> Unit,
    onViewChange: (CollectionView) -> Unit,
    onChangeToken: () -> Unit,
    modifier: Modifier = Modifier,
    version: String = BuildConfig.VERSION_NAME,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(SETTINGS_LIST),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "title") {
            Text(
                stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        item(key = "lists") {
            Section(stringResource(R.string.settings_lists)) {
                Text(stringResource(R.string.settings_lists_hint), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.settings_default_sort), style = MaterialTheme.typography.titleMedium)
                Choices(
                    listOf(
                        CollectionSort.ARTIST to R.string.sort_artist,
                        CollectionSort.YEAR_ASC to R.string.sort_year_asc,
                        CollectionSort.YEAR_DESC to R.string.sort_year_desc,
                        CollectionSort.TITLE to R.string.sort_title,
                    ),
                    selected = state.sort,
                    onSelect = onSortChange,
                )
                Text(stringResource(R.string.settings_default_view), style = MaterialTheme.typography.titleMedium)
                Choices(
                    listOf(CollectionView.SHELF to R.string.settings_view_shelf, CollectionView.LIST to R.string.settings_view_list),
                    selected = state.view,
                    onSelect = onViewChange,
                )
            }
        }
        item(key = "token") {
            Section(stringResource(R.string.settings_token)) {
                Text(
                    stringResource(
                        when (state.token) {
                            TokenStatus.VALID -> R.string.settings_token_valid
                            TokenStatus.REJECTED -> R.string.settings_token_rejected
                            TokenStatus.MISSING -> R.string.settings_token_missing
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                PillButton(
                    stringResource(R.string.settings_token_change),
                    onChangeToken,
                    style = PillButtonStyle.Outlined,
                    icon = Icons.Rounded.Key,
                )
            }
        }
        item(key = "about") { About(version) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(options: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(stringResource(label)) },
                shape = MaterialTheme.shapes.extraLarge,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.semantics { role = Role.RadioButton },
            )
        }
    }
}

/** Acerca de: versión, fuentes de datos y atribuciones (RF-13, ADR-005). */
@Composable
private fun About(version: String) {
    val uriHandler = LocalUriHandler.current
    Section(stringResource(R.string.settings_about)) {
        BiblioLogo()
        Text(stringResource(R.string.settings_version, version), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.settings_sources), style = MaterialTheme.typography.bodyMedium)
        // Texto exacto que piden los términos de Discogs, en inglés y enlazado (ADR-005).
        Text(
            buildAnnotatedString {
                withLink(
                    LinkAnnotation.Url(
                        DISCOGS_URL,
                        TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)),
                    ) { uriHandler.openUri(DISCOGS_URL) },
                ) { append("Data provided by Discogs") }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(stringResource(R.string.settings_discogs_disclaimer), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.settings_discogs_disclaimer_es), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.settings_musicbrainz), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.settings_font), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

private const val DISCOGS_URL = "https://www.discogs.com"
