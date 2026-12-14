package com.bibliovinilo.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.catalog.CatalogProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Búsqueda manual (RF-03): texto libre (artista, título) y/o número de catálogo, solo vinilo.
 * Si llega una consulta inicial (código sin resultados, RF-02), se busca al abrir.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
) : ViewModel() {

    private val _query = MutableStateFlow(savedStateHandle.get<String>("query").orEmpty())
    val query: StateFlow<String> = _query.asStateFlow()

    private val _catno = MutableStateFlow("")
    val catno: StateFlow<String> = _catno.asStateFlow()

    private val loader = PagedLoader(viewModelScope)
    val results: StateFlow<PagedState> = loader.state

    init {
        if (_query.value.isNotBlank()) submit()
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onCatnoChange(value: String) {
        _catno.value = value
    }

    val canSubmit: Boolean get() = _query.value.isNotBlank() || _catno.value.isNotBlank()

    fun submit() {
        val text = _query.value.trim()
        val catalogNumber = _catno.value.trim().ifBlank { null }
        if (text.isEmpty() && catalogNumber == null) return
        loader.start { after -> catalog.searchByText(text, catalogNumber, after) }
    }

    fun loadMore() = loader.loadMore()

    fun retry() = loader.retry()
}
