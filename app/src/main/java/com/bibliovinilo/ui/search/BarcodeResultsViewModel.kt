package com.bibliovinilo.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BarcodeSearchState {
    data object Loading : BarcodeSearchState

    /** Un único resultado: se abre su ficha directamente. */
    data class Single(val candidate: EditionCandidate) : BarcodeSearchState

    /** Varias ediciones comparten el código: el usuario elige la suya. */
    data class Multiple(val candidates: List<EditionCandidate>) : BarcodeSearchState

    /** Ningún catálogo la conoce: búsqueda manual prellenada con el código. */
    data object Empty : BarcodeSearchState

    data class Failed(val reason: SearchFailure) : BarcodeSearchState
}

/**
 * Búsqueda por código de barras (RF-02). El proveedor ya pregunta a Discogs y, si no hay
 * resultados o falla, a MusicBrainz (T-22).
 */
@HiltViewModel
class BarcodeResultsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
) : ViewModel() {

    /** Clave = nombre de la propiedad de [com.bibliovinilo.ui.navigation.BarcodeResultsRoute]. */
    val barcode: String = requireNotNull(savedStateHandle.get<String>("barcode")) { "Falta el código" }

    private val _state = MutableStateFlow<BarcodeSearchState>(BarcodeSearchState.Loading)
    val state: StateFlow<BarcodeSearchState> = _state.asStateFlow()

    init {
        search()
    }

    fun retry() = search()

    private fun search() {
        _state.value = BarcodeSearchState.Loading
        viewModelScope.launch {
            _state.value = try {
                val candidates = catalog.searchByBarcode(barcode).map { it.toCandidate() }
                when (candidates.size) {
                    0 -> BarcodeSearchState.Empty
                    1 -> BarcodeSearchState.Single(candidates.single())
                    else -> BarcodeSearchState.Multiple(candidates)
                }
            } catch (e: CatalogException) {
                BarcodeSearchState.Failed(e.toFailure())
            }
        }
    }
}
