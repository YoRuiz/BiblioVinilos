package com.bibliovinilo.ui.release

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.ui.search.SearchFailure
import com.bibliovinilo.ui.search.toFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ReleaseDetailState {
    data object Loading : ReleaseDetailState
    data class Loaded(val detail: ReleaseDetail) : ReleaseDetailState
    data class Failed(val reason: SearchFailure) : ReleaseDetailState
}

/** Carga la ficha de una edición del catálogo. Provisional hasta T-40 (ficha completa). */
@HiltViewModel
class ReleaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
) : ViewModel() {

    private val externalId: String = requireNotNull(savedStateHandle.get<String>("externalId")) { "Falta la edición" }

    private val _state = MutableStateFlow<ReleaseDetailState>(ReleaseDetailState.Loading)
    val state: StateFlow<ReleaseDetailState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _state.value = ReleaseDetailState.Loading
        viewModelScope.launch {
            _state.value = try {
                ReleaseDetailState.Loaded(catalog.getRelease(externalId))
            } catch (e: CatalogException) {
                ReleaseDetailState.Failed(e.toFailure())
            }
        }
    }
}
