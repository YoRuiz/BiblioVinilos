package com.bibliovinilo.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.Section
import com.bibliovinilo.domain.sort.sectionsFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** Estado de una lista de la colección (RF-07). */
sealed interface CollectionState {
    data object Loading : CollectionState

    /** La lista no tiene ningún disco. */
    data object Empty : CollectionState

    data class Loaded(
        val sections: List<Section<CollectionItem>>,
        /** Discos de la lista, sin filtrar (contador). */
        val total: Int,
        /** Discos que pasan el filtro. */
        val shown: Int,
    ) : CollectionState
}

/**
 * Biblioteca o Wishlist ordenada, agrupada y filtrada, desde Room y sin conexión (RF-07, RNF-01).
 * El orden y el filtro se conservan al girar la pantalla o volver de la ficha.
 */
abstract class CollectionViewModel(
    list: CollectionList,
    repository: CollectionRepository,
    json: Json,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    val sort: StateFlow<CollectionSort> = savedState.getStateFlow(KEY_SORT, CollectionSort.ARTIST)
    val query: StateFlow<String> = savedState.getStateFlow(KEY_QUERY, "")

    val state: StateFlow<CollectionState> =
        collectionState(repository.observeList(list).map { entries -> entries.map { it.toItem(json) } }, sort, query)
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CollectionState.Loading)

    fun onSortChange(value: CollectionSort) {
        savedState[KEY_SORT] = value
    }

    fun onQueryChange(value: String) {
        savedState[KEY_QUERY] = value
    }

    private companion object {
        const val KEY_SORT = "sort"
        const val KEY_QUERY = "query"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** Combina los discos con el orden y el filtro; separado para probarlo sin Room. */
fun collectionState(
    items: Flow<List<CollectionItem>>,
    sort: Flow<CollectionSort>,
    query: Flow<String>,
): Flow<CollectionState> = combine(items, sort, query) { all, currentSort, currentQuery ->
    if (all.isEmpty()) {
        CollectionState.Empty
    } else {
        val filtered = all.filteredBy(currentQuery)
        CollectionState.Loaded(filtered.sectionsFor(currentSort), total = all.size, shown = filtered.size)
    }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: CollectionRepository,
    json: Json,
    savedState: SavedStateHandle,
) : CollectionViewModel(CollectionList.LIBRARY, repository, json, savedState)

@HiltViewModel
class WishlistViewModel @Inject constructor(
    repository: CollectionRepository,
    json: Json,
    savedState: SavedStateHandle,
) : CollectionViewModel(CollectionList.WISHLIST, repository, json, savedState)
