package com.bibliovinilo.ui.release

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.CollectionActions
import com.bibliovinilo.domain.CollectionStatusReader
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.ui.search.SearchFailure
import com.bibliovinilo.ui.search.toFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ReleaseDetailState {
    data object Loading : ReleaseDetailState
    data class Loaded(
        val detail: ReleaseDetail,
        val status: ListStatus = ListStatus.NONE,
        /** Guardando la edición y su portada: los botones de añadir se desactivan. */
        val saving: Boolean = false,
    ) : ReleaseDetailState
    data class Failed(val reason: SearchFailure) : ReleaseDetailState
}

/** Aviso tras pulsar un botón de añadir (RF-05, RF-06), para mostrarlo una vez. */
enum class DetailMessage { ADDED_TO_LIBRARY, MOVED_TO_LIBRARY, ADDED_TO_WISHLIST, ALREADY_OWNED, ALREADY_IN_WISHLIST, SAVE_FAILED }

/** Ficha completa de una edición del catálogo (RF-04), si ya está en alguna lista y añadirla (RF-05, RF-06). */
@HiltViewModel
class ReleaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
    private val collection: CollectionStatusReader,
    private val actions: CollectionActions,
) : ViewModel() {

    private val externalId: String = requireNotNull(savedStateHandle.get<String>("externalId")) { "Falta la edición" }

    private val _state = MutableStateFlow<ReleaseDetailState>(ReleaseDetailState.Loading)
    val state: StateFlow<ReleaseDetailState> = _state.asStateFlow()

    private val _message = MutableStateFlow<DetailMessage?>(null)
    val message: StateFlow<DetailMessage?> = _message.asStateFlow()

    private var statusJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    fun messageShown() {
        _message.value = null
    }

    /** RF-05: si estaba en la Wishlist, se mueve (RF-09). */
    fun addToLibrary() = save { detail ->
        when (actions.addToLibrary(detail)) {
            AddToLibraryResult.Added -> DetailMessage.ADDED_TO_LIBRARY
            AddToLibraryResult.MovedFromWishlist -> DetailMessage.MOVED_TO_LIBRARY
            AddToLibraryResult.AlreadyInLibrary -> null
        }
    }

    /** RF-06: si ya está en la Biblioteca, «Ya lo tienes» y no se añade (R-03). */
    fun addToWishlist() = save { detail ->
        when (actions.addToWishlist(detail)) {
            AddToWishlistResult.Added -> DetailMessage.ADDED_TO_WISHLIST
            AddToWishlistResult.AlreadyOwned -> DetailMessage.ALREADY_OWNED
            AddToWishlistResult.AlreadyInWishlist -> DetailMessage.ALREADY_IN_WISHLIST
        }
    }

    private fun save(action: suspend (ReleaseDetail) -> DetailMessage?) {
        val loaded = _state.value as? ReleaseDetailState.Loaded ?: return
        if (loaded.saving) return
        _state.update { (it as? ReleaseDetailState.Loaded)?.copy(saving = true) ?: it }
        viewModelScope.launch {
            val result = try {
                action(loaded.detail)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // Fallo de la base de datos o del disco: se avisa y la ficha sigue usable.
                DetailMessage.SAVE_FAILED
            }
            _state.update { (it as? ReleaseDetailState.Loaded)?.copy(saving = false) ?: it }
            _message.value = result
        }
    }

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
