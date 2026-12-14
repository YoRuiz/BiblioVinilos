package com.bibliovinilo.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.R
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle
import com.bibliovinilo.ui.theme.BiblioPalette

@Composable
fun BarcodeResultsScreen(
    onOpenRelease: (externalId: String, replaceResults: Boolean) -> Unit,
    onManualSearch: (query: String) -> Unit,
    onScanAgain: () -> Unit,
    onBack: () -> Unit,
    viewModel: BarcodeResultsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Un único resultado: directo a la ficha, sin pasar por el selector (RF-02).
    LaunchedEffect(state) {
        (state as? BarcodeSearchState.Single)?.let { onOpenRelease(it.candidate.externalId, true) }
    }
    BarcodeResultsContent(
        barcode = viewModel.barcode,
        state = state,
        onSelect = { onOpenRelease(it, false) },
        onRetry = viewModel::retry,
        onManualSearch = { onManualSearch(viewModel.barcode) },
        onScanAgain = onScanAgain,
        onBack = onBack,
    )
}

@Composable
fun BarcodeResultsContent(
    barcode: String,
    state: BarcodeSearchState,
    onSelect: (externalId: String) -> Unit,
    onRetry: () -> Unit,
    onManualSearch: () -> Unit,
    onScanAgain: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                stringResource(R.string.results_code, barcode),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (state) {
            BarcodeSearchState.Loading, is BarcodeSearchState.Single -> Loading()
            is BarcodeSearchState.Multiple -> CandidateList(state.candidates, onSelect)
            BarcodeSearchState.Empty -> EmptyState(
                message = stringResource(R.string.results_empty),
                labelColor = BiblioPalette.Sky,
                action = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PillButton(stringResource(R.string.scanner_manual_search), onManualSearch, icon = Icons.Rounded.Search)
                        PillButton(
                            stringResource(R.string.results_scan_again),
                            onScanAgain,
                            style = PillButtonStyle.Outlined,
                            icon = Icons.Rounded.QrCodeScanner,
                        )
                    }
                },
            )
            is BarcodeSearchState.Failed -> EmptyState(
                message = stringResource(state.reason.messageRes()),
                labelColor = BiblioPalette.Coral,
                action = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PillButton(stringResource(R.string.action_retry), onRetry, icon = Icons.Rounded.Refresh)
                        PillButton(
                            stringResource(R.string.scanner_manual_search),
                            onManualSearch,
                            style = PillButtonStyle.Outlined,
                            icon = Icons.Rounded.Search,
                        )
                    }
                },
            )
        }
    }
}

fun SearchFailure.messageRes(): Int = when (this) {
    SearchFailure.OFFLINE -> R.string.error_offline
    SearchFailure.BUSY -> R.string.error_busy
    SearchFailure.UNAUTHORIZED -> R.string.error_unauthorized
    SearchFailure.UNAVAILABLE -> R.string.error_unavailable
}

@Composable
private fun Loading() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.results_loading), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CandidateList(candidates: List<EditionCandidate>, onSelect: (String) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(
                    pluralStringResource(R.plurals.results_count, candidates.size, candidates.size),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.results_choose),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(candidates, key = { it.externalId }) { candidate ->
            CandidateCard(candidate, onClick = { onSelect(candidate.externalId) })
        }
    }
}
