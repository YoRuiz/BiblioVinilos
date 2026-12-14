package com.bibliovinilo.ui.search

import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.PageToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de una lista paginada de ediciones (búsqueda manual y ediciones de una obra, RF-03). */
sealed interface PagedState {
    data object Idle : PagedState
    data object Loading : PagedState
    data object Empty : PagedState
    data class Failed(val reason: SearchFailure) : PagedState
    data class Loaded(
        val items: List<EditionCandidate>,
        val totalItems: Int?,
        val next: PageToken?,
        val loadingMore: Boolean = false,
        val loadMoreFailed: SearchFailure? = null,
    ) : PagedState {
        val hasMore: Boolean get() = next != null
    }
}

/**
 * Carga páginas con «Cargar más». Si una página falla, la lista ya cargada se conserva y se
 * puede reintentar solo esa página (P-03). Las ediciones repetidas entre páginas se descartan.
 */
class PagedLoader(private val scope: CoroutineScope) {

    private val _state = MutableStateFlow<PagedState>(PagedState.Idle)
    val state: StateFlow<PagedState> = _state.asStateFlow()

    private var fetch: (suspend (PageToken?) -> CatalogPage)? = null
    private var job: Job? = null

    fun start(fetchPage: suspend (PageToken?) -> CatalogPage) {
        fetch = fetchPage
        job?.cancel()
        _state.value = PagedState.Loading
        job = scope.launch {
            _state.value = try {
                var page = fetchPage(null)
                // MusicBrainz filtra el vinilo después de pedir la página: puede llegar vacía con más detrás.
                var skipped = 0
                while (page.items.isEmpty() && page.next != null && skipped < MAX_EMPTY_PAGES) {
                    page = fetchPage(page.next)
                    skipped++
                }
                val items = page.items.map { it.toCandidate() }.distinctBy { it.externalId }
                if (items.isEmpty()) PagedState.Empty else PagedState.Loaded(items, page.totalItems, page.next)
            } catch (e: CatalogException) {
                PagedState.Failed(e.toFailure())
            }
        }
    }

    fun retry() {
        fetch?.let(::start)
    }

    fun loadMore() {
        val current = _state.value as? PagedState.Loaded ?: return
        val token = current.next ?: return
        val fetchPage = fetch ?: return
        if (current.loadingMore) return
        _state.value = current.copy(loadingMore = true, loadMoreFailed = null)
        job = scope.launch {
            try {
                val page = fetchPage(token)
                _state.update { state ->
                    val loaded = state as? PagedState.Loaded ?: return@update state
                    val known = loaded.items.mapTo(HashSet()) { it.externalId }
                    val fresh = page.items.map { it.toCandidate() }.filter { known.add(it.externalId) }
                    loaded.copy(items = loaded.items + fresh, next = page.next, loadingMore = false)
                }
            } catch (e: CatalogException) {
                _state.update { (it as? PagedState.Loaded)?.copy(loadingMore = false, loadMoreFailed = e.toFailure()) ?: it }
            }
        }
    }

    private companion object {
        const val MAX_EMPTY_PAGES = 3
    }

    fun clear() {
        job?.cancel()
        fetch = null
        _state.value = PagedState.Idle
    }
}
