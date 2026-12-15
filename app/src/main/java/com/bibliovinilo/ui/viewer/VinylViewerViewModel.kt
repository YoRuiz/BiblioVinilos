package com.bibliovinilo.ui.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.VinylColor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Lo que necesita el visor de un disco guardado; todo sale del móvil (RF-10, sin conexión). */
data class ViewerDisc(
    val title: String,
    val artist: String,
    val coverPath: String?,
    val labelPath: String?,
    val vinyl: VinylColor,
    val seed: Int,
)

sealed interface ViewerState {
    data object Loading : ViewerState

    /** El disco ya no está en ninguna lista (p. ej. se borró): no hay nada que mostrar. */
    data object NotSaved : ViewerState

    data class Ready(val disc: ViewerDisc) : ViewerState
}

/** T-61: el disco guardado que se ve en 3D, a partir de la edición de la ficha. */
@HiltViewModel
class VinylViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: CollectionRepository,
) : ViewModel() {

    private val source = CatalogSourceId.valueOf(requireNotNull(savedStateHandle.get<String>("source")) { "Falta la fuente" })
    private val externalId: String = requireNotNull(savedStateHandle.get<String>("externalId")) { "Falta la edición" }

    val state: StateFlow<ViewerState> = repository.observeEntry(source, externalId)
        .map { entry ->
            if (entry == null) {
                ViewerState.NotSaved
            } else {
                val release = entry.release
                ViewerState.Ready(
                    ViewerDisc(
                        title = release.title,
                        artist = release.artistDisplay,
                        coverPath = release.coverLocalPath,
                        labelPath = release.labelImageLocalPath,
                        vinyl = VinylColor.fromStored(release.vinylColor, release.vinylColorHex),
                        seed = release.id.hashCode(),
                    ),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ViewerState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
