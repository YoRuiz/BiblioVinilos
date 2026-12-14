package com.bibliovinilo.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.R
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.groupThousands
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.theme.BiblioPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Ediciones en vinilo de una obra (RF-03: «desde el resultado de una obra se puede navegar a sus ediciones»). */
@HiltViewModel
class WorkEditionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
) : ViewModel() {

    private val workId: String = requireNotNull(savedStateHandle.get<String>("workId")) { "Falta la obra" }
    val title: String = savedStateHandle.get<String>("title").orEmpty()
    val artist: String = savedStateHandle.get<String>("artist").orEmpty()

    private val loader = PagedLoader(viewModelScope)
    val editions: StateFlow<PagedState> = loader.state

    init {
        loader.start { after -> catalog.getWorkEditions(workId, after) }
    }

    fun loadMore() = loader.loadMore()

    fun retry() = loader.retry()
}

@Composable
fun WorkEditionsScreen(
    onOpenRelease: (externalId: String) -> Unit,
    onBack: () -> Unit,
    viewModel: WorkEditionsViewModel = hiltViewModel(),
) {
    val editions by viewModel.editions.collectAsStateWithLifecycle()
    WorkEditionsContent(
        title = viewModel.title,
        artist = viewModel.artist,
        editions = editions,
        onSelect = { onOpenRelease(it.externalId) },
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onBack = onBack,
    )
}

@Composable
fun WorkEditionsContent(
    title: String,
    artist: String,
    editions: PagedState,
    onSelect: (EditionCandidate) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (artist.isNotBlank()) {
                    Text(
                        artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        when (editions) {
            PagedState.Idle, PagedState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
            PagedState.Empty -> EmptyState(stringResource(R.string.work_empty), labelColor = BiblioPalette.Sky)
            is PagedState.Failed -> EmptyState(
                message = stringResource(editions.reason.messageRes()),
                labelColor = BiblioPalette.Coral,
                action = { PillButton(stringResource(R.string.action_retry), onRetry, icon = Icons.Rounded.Refresh) },
            )
            is PagedState.Loaded -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "count") {
                    Text(
                        editions.totalItems?.let {
                            pluralStringResource(R.plurals.work_count, it, groupThousands(it.toLong()))
                        } ?: stringResource(R.string.work_editions),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
                    )
                }
                pagedCandidates(editions, onSelect = onSelect, onLoadMore = onLoadMore)
            }
        }
    }
}
