package com.bibliovinilo.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.R
import com.bibliovinilo.domain.catalog.groupThousands
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle
import com.bibliovinilo.ui.theme.BiblioPalette

/** Pestaña Buscar (RF-03): texto libre y/o número de catálogo, solo vinilo, y acceso al escáner. */
@Composable
fun SearchScreen(
    onScan: () -> Unit,
    onOpenRelease: (externalId: String) -> Unit,
    onOpenWork: (EditionCandidate) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val catno by viewModel.catno.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    SearchContent(
        query = query,
        catno = catno,
        results = results,
        onQueryChange = viewModel::onQueryChange,
        onCatnoChange = viewModel::onCatnoChange,
        onSubmit = viewModel::submit,
        onScan = onScan,
        onSelect = { onOpenRelease(it.externalId) },
        onOpenWork = onOpenWork,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
    )
}

@Composable
fun SearchContent(
    query: String,
    catno: String,
    results: PagedState,
    onQueryChange: (String) -> Unit,
    onCatnoChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onScan: () -> Unit,
    onSelect: (EditionCandidate) -> Unit,
    onOpenWork: (EditionCandidate) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        onSubmit()
    }
    val canSubmit = query.isNotBlank() || catno.isNotBlank()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "form") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text(stringResource(R.string.search_field)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (canSubmit) submit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = catno,
                    onValueChange = onCatnoChange,
                    label = { Text(stringResource(R.string.search_catno)) },
                    leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (canSubmit) submit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillButton(stringResource(R.string.search_submit), submit, icon = Icons.Rounded.Search, enabled = canSubmit)
                    PillButton(stringResource(R.string.search_scan_short), onScan, style = PillButtonStyle.Tonal, icon = Icons.Rounded.QrCodeScanner)
                }
            }
        }
        when (results) {
            PagedState.Idle -> item(key = "idle") {
                EmptyState(stringResource(R.string.search_placeholder), labelColor = BiblioPalette.Sky)
            }
            PagedState.Loading -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            }
            PagedState.Empty -> item(key = "empty") {
                EmptyState(stringResource(R.string.search_empty), labelColor = BiblioPalette.Sky)
            }
            is PagedState.Failed -> item(key = "failed") {
                EmptyState(
                    message = stringResource(results.reason.messageRes()),
                    labelColor = BiblioPalette.Coral,
                    action = { PillButton(stringResource(R.string.action_retry), onRetry, icon = Icons.Rounded.Refresh) },
                )
            }
            is PagedState.Loaded -> {
                item(key = "count") {
                    Text(
                        results.totalItems?.let {
                            pluralStringResource(R.plurals.search_count, it, groupThousands(it.toLong()))
                        } ?: stringResource(R.string.search_results),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                }
                pagedCandidates(results, onSelect = onSelect, onLoadMore = onLoadMore, onOtherEditions = onOpenWork)
            }
        }
    }
}
