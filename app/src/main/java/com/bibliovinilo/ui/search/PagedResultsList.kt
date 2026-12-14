package com.bibliovinilo.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bibliovinilo.R
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle

/** Tarjetas de una lista paginada y, al final, «Cargar más» o el error de esa página. */
fun LazyListScope.pagedCandidates(
    state: PagedState.Loaded,
    onSelect: (EditionCandidate) -> Unit,
    onLoadMore: () -> Unit,
    onOtherEditions: ((EditionCandidate) -> Unit)? = null,
) {
    items(state.items, key = { it.externalId }) { candidate ->
        CandidateCard(
            candidate = candidate,
            onClick = { onSelect(candidate) },
            onOtherEditions = onOtherEditions?.takeIf { candidate.workId != null }?.let { { it(candidate) } },
        )
    }
    if (state.hasMore || state.loadMoreFailed != null) {
        item(key = "load-more") {
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                when {
                    state.loadingMore -> CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    state.loadMoreFailed != null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            stringResource(state.loadMoreFailed.messageRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        PillButton(stringResource(R.string.action_retry), onLoadMore, style = PillButtonStyle.Outlined, icon = Icons.Rounded.Refresh)
                    }
                    else -> PillButton(stringResource(R.string.search_load_more), onLoadMore, style = PillButtonStyle.Tonal, icon = Icons.Rounded.ExpandMore)
                }
            }
        }
    }
}
