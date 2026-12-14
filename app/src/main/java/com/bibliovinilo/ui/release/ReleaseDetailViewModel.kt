package com.bibliovinilo.ui.release

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.CollectionStatusReader
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.ui.search.SearchFailure
import com.bibliovinilo.ui.search.toFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ReleaseDetailState {
    data object Loading : ReleaseDetailState
    data class Loaded(val detail: ReleaseDetail, val status: ListStatus = ListStatus.NONE) : ReleaseDetailState
    data class Failed(val reason: SearchFailure) : ReleaseDetailState
}

/** Ficha completa de una edición del catálogo (RF-04) y si ya está en alguna lista. */
@HiltViewModel
class ReleaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
    private val collection: CollectionStatusReader,
) : ViewModel() {

    private val externalId: String = requireNotNull(savedStateHandle.get<String>("externalId")) { "Falta la edición" }

    private val _state = MutableStateFlow<ReleaseDetailState>(ReleaseDetailState.Loading)
    val state: StateFlow<ReleaseDetailState> = _state.asStateFlow()

    private var statusJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _state.value = ReleaseDetailState.Loading
        viewModelScope.launch {
            val detail = try {
                catalog.getRelease(externalId)
            } catch (e: CatalogException) {
                _state.value = ReleaseDetailState.Failed(e.toFailure())
                return@launch
            }
            _state.value = ReleaseDetailState.Loaded(detail)
            statusJob?.cancel()
            statusJob = launch {
                collection.observeStatus(detail.source, detail.externalId).collect { status ->
                    _state.update { (it as? ReleaseDetailState.Loaded)?.copy(status = status) ?: it }
                }
            }
        }
    }
}
