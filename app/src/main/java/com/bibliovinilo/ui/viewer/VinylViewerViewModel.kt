package com.bibliovinilo.ui.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.vinylDiscCount
import com.bibliovinilo.data.repository.storedFormats
import kotlinx.serialization.json.Json
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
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
    /** Vinilos de la edición (T-64); 1 si el catálogo no lo dice. */
    val discs: Int = 1,
)

sealed interface ViewerState {
    data object Loading : ViewerState

    /** El disco ya no está en ninguna lista (p. ej. se borró): no hay nada que mostrar. */
    data object NotSaved : ViewerState

    /** [supports3d]: si es `false`, el disco se ve solo en 2D (RF-10, RNF-04). */
    data class Ready(val disc: ViewerDisc, val supports3d: Boolean) : ViewerState
}

/** T-61: el disco guardado que se ve en 3D, a partir de la edición de la ficha. */
@HiltViewModel
class VinylViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: CollectionRepository,
    support: ViewerSupport,
    json: Json,
) : ViewModel() {

    /** Se mira una vez: carga las bibliotecas del motor 3D, fuera del hilo principal. */
    private val supports3d by lazy { support.canRender3d() }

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
                        discs = vinylDiscCount(release.storedFormats(json))?.coerceAtLeast(1) ?: 1,
                    ),
                    supports3d = supports3d,
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ViewerState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
