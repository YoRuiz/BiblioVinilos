package com.bibliovinilo.ui.release

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.CollectionActions
import com.bibliovinilo.domain.CollectionStatusReader
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.RemovedRelease
import kotlinx.coroutines.NonCancellable
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.spotify.SpotifyLink
import com.bibliovinilo.domain.spotify.SpotifyLinkResolver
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
        /** Adónde lleva «Abrir en Spotify»; nulo mientras se busca (RF-11). */
        val spotify: SpotifyLink? = null,
        /** Se pulsó «Abrir en Spotify» antes de tener el enlace: se abrirá en cuanto llegue. */
        val openingSpotify: Boolean = false,
    ) : ReleaseDetailState
    data class Failed(val reason: SearchFailure) : ReleaseDetailState
}

/** Aviso tras pulsar un botón de añadir o borrar (RF-05, RF-06, RF-08), para mostrarlo una vez. */
enum class DetailMessage {
    ADDED_TO_LIBRARY, MOVED_TO_LIBRARY, ADDED_TO_WISHLIST, ALREADY_OWNED, ALREADY_IN_WISHLIST, SAVE_FAILED,
    REMOVED, REMOVE_FAILED,
}

/** Ficha completa de una edición del catálogo (RF-04), si ya está en alguna lista y añadirla (RF-05, RF-06). */
@HiltViewModel
class ReleaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogProvider,
    private val collection: CollectionStatusReader,
    private val actions: CollectionActions,
    private val spotifyLinks: SpotifyLinkResolver,
) : ViewModel() {

    private val externalId: String = requireNotNull(savedStateHandle.get<String>("externalId")) { "Falta la edición" }

    private val _state = MutableStateFlow<ReleaseDetailState>(ReleaseDetailState.Loading)
    val state: StateFlow<ReleaseDetailState> = _state.asStateFlow()

    private val _message = MutableStateFlow<DetailMessage?>(null)
    val message: StateFlow<DetailMessage?> = _message.asStateFlow()

    private var statusJob: Job? = null

    private val _openUrl = MutableStateFlow<String?>(null)

    /** URL que la pantalla debe abrir una vez (Spotify, RF-11). */
    val openUrl: StateFlow<String?> = _openUrl.asStateFlow()

    /** RF-11: abre el álbum o la búsqueda; si aún se está buscando el enlace, en cuanto llegue. */
    fun openSpotify() {
        val loaded = _state.value as? ReleaseDetailState.Loaded ?: return
        val link = loaded.spotify
        if (link != null) _openUrl.value = link.url
        else _state.update { (it as? ReleaseDetailState.Loaded)?.copy(openingSpotify = true) ?: it }
    }

    fun urlOpened() {
        _openUrl.value = null
    }

    private fun resolveSpotify(detail: ReleaseDetail) = viewModelScope.launch {
        val link = try {
            spotifyLinks.resolve(detail)
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            // Fallo inesperado (p. ej. de la base de datos): la búsqueda siempre sirve (RF-11).
            SpotifyLink.searchFor(detail)
        }
        val waiting = (_state.value as? ReleaseDetailState.Loaded)?.openingSpotify == true
        _state.update { (it as? ReleaseDetailState.Loaded)?.copy(spotify = link, openingSpotify = false) ?: it }
        if (waiting) _openUrl.value = link.url
    }

    private val _confirmingRemoval = MutableStateFlow(false)

    /** Se está pidiendo confirmación para borrar el disco de su lista (RF-08). */
    val confirmingRemoval: StateFlow<Boolean> = _confirmingRemoval.asStateFlow()

    /** Lo borrado con el último [DetailMessage.REMOVED], para «Deshacer». */
    var lastRemoved: RemovedRelease? = null
        private set

    fun requestRemove() {
        val loaded = _state.value as? ReleaseDetailState.Loaded ?: return
        if (loaded.status != ListStatus.NONE) _confirmingRemoval.value = true
    }

    fun cancelRemove() {
        _confirmingRemoval.value = false
    }

    /** RF-08: se quita de su lista (la otra no cambia) y se ofrece «Deshacer». */
    fun confirmRemove() {
        _confirmingRemoval.value = false
        save(failure = DetailMessage.REMOVE_FAILED, action = { detail ->
            actions.remove(detail.source, detail.externalId)?.let { removed ->
                lastRemoved = removed
                DetailMessage.REMOVED
            }
        })
    }

    /** «Deshacer» pulsado: vuelve a su lista con sus fechas. */
    fun undoRemove(removed: RemovedRelease) {
        viewModelScope.launch(NonCancellable) { actions.undoRemove(removed) }
    }

    /** El aviso se ha ido sin deshacer (también al salir de la ficha): el borrado es definitivo. */
    fun commitRemoval(removed: RemovedRelease) {
        viewModelScope.launch(NonCancellable) { actions.commitRemoval(removed) }
    }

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
        save(action, failure = DetailMessage.SAVE_FAILED)
    }

    private fun save(action: suspend (ReleaseDetail) -> DetailMessage?, failure: DetailMessage) {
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
                failure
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
            resolveSpotify(detail)
            statusJob?.cancel()
            statusJob = launch {
                collection.observeStatus(detail.source, detail.externalId).collect { status ->
                    _state.update { (it as? ReleaseDetailState.Loaded)?.copy(status = status) ?: it }
                }
            }
        }
    }
}
