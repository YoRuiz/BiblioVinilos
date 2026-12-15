package com.bibliovinilo.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.data.db.CollectionItemEntity
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.data.repository.CollectionService
import com.bibliovinilo.data.repository.storedBarcodes
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.domain.export.PdfRecord
import com.bibliovinilo.domain.export.WishlistPdf
import com.bibliovinilo.domain.export.WishlistPdfExporter
import com.bibliovinilo.domain.settings.AppSettings
import com.bibliovinilo.domain.sort.sortedFor
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import com.bibliovinilo.domain.sort.Section
import com.bibliovinilo.domain.sort.sectionsFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** Las dos vistas de RF-07. */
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

/** Avisos de la lista que se muestran en el snackbar. */
sealed interface CollectionMessage {
    /** RF-09: la edición ha pasado de la Wishlist a la Biblioteca. */
    data class MovedToLibrary(val title: String) : CollectionMessage

    data object MoveFailed : CollectionMessage

    /** RF-08: borrado, con «Deshacer» durante unos segundos. */
    data class Removed(val title: String, val removed: CollectionItemEntity) : CollectionMessage

    data object RemoveFailed : CollectionMessage

    /** RF-15: el PDF se ha guardado en Descargas con ese nombre. */
    data class ExportSaved(val fileName: String) : CollectionMessage

    data object ExportFailed : CollectionMessage
}

/** Pasos de «Exportar PDF» de la Wishlist (RF-15). */
sealed interface ExportStep {
    data object Hidden : ExportStep

    /** Eligiendo disposición y si se guarda o se comparte. */
    data object Choosing : ExportStep

    data object Working : ExportStep

    /** Primera vez que se comparte: aviso de uso personal de las carátulas (ADR-008). */
    data object ShareNotice : ExportStep

    /** PDF listo: la pantalla abre el menú de compartir de Android con [uri]. */
    data class Share(val uri: String) : ExportStep
}

/**
 * Biblioteca o Wishlist ordenada, agrupada y filtrada, desde Room y sin conexión (RF-07, RNF-01).
 * El orden y el filtro se conservan al girar la pantalla o volver de la ficha. El orden y la
 * vista empiezan con los de Ajustes (RF-13); cambiarlos aquí no toca el valor por defecto.
 */
abstract class CollectionViewModel(
    list: CollectionList,
    protected val repository: CollectionRepository,
    private val service: CollectionService,
    protected val json: Json,
    private val savedState: SavedStateHandle,
    protected val settings: AppSettings,
) : ViewModel() {

    private val _pendingRemoval = MutableStateFlow<CollectionItem?>(null)

    /** Disco cuyo borrado espera confirmación (RF-08). */
    val pendingRemoval: StateFlow<CollectionItem?> = _pendingRemoval.asStateFlow()

    fun requestRemove(item: CollectionItem) {
        _pendingRemoval.value = item
    }

    fun cancelRemove() {
        _pendingRemoval.value = null
    }

    /** Confirmado: se quita de esta lista (la otra no cambia) y se ofrece «Deshacer». */
    fun confirmRemove() {
        val item = _pendingRemoval.value ?: return
        _pendingRemoval.value = null
        viewModelScope.launch {
            try {
                service.remove(item.releaseId)?.let { show(CollectionMessage.Removed(item.title, it)) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                show(CollectionMessage.RemoveFailed)
            }
        }
    }

    /** «Deshacer» pulsado: vuelve a la lista con sus fechas. */
    fun undoRemove(removed: CollectionItemEntity) {
        viewModelScope.launch(NonCancellable) { service.undoRemove(removed) }
    }

    /** El aviso se ha ido sin deshacer: el borrado es definitivo (y se limpian portadas, ADR-005). */
    fun commitRemoval(removed: CollectionItemEntity) {
        viewModelScope.launch(NonCancellable) { service.commitRemoval(removed.releaseId) }
    }

    private val _message = MutableStateFlow<CollectionMessage?>(null)
    val message: StateFlow<CollectionMessage?> = _message.asStateFlow()

    /** El snackbar ya ha recogido el aviso. */
    fun messageShown() {
        _message.value = null
    }

    protected fun show(message: CollectionMessage) {
        _message.value = message
    }

    /** El elegido en esta lista o, si no, el de Ajustes. La lista espera a saberlo para no saltar. */
    private val chosenSort: Flow<CollectionSort> =
        combine(savedState.getStateFlow<CollectionSort?>(KEY_SORT, null), settings.defaultSort) { chosen, default ->
            chosen ?: default
        }
    val sort: StateFlow<CollectionSort> = chosenSort.stateIn(viewModelScope, SharingStarted.Eagerly, CollectionSort.ARTIST)
    val query: StateFlow<String> = savedState.getStateFlow(KEY_QUERY, "")

    /** La elegida en esta lista o, si no, la de Ajustes (estantería si no se ha tocado, RF-07). */
    private val chosenView: Flow<CollectionView> =
        combine(savedState.getStateFlow<CollectionView?>(KEY_VIEW, null), settings.defaultView) { chosen, default ->
            chosen ?: default
        }
    val view: StateFlow<CollectionView> = chosenView.stateIn(viewModelScope, SharingStarted.Eagerly, CollectionView.SHELF)

    fun onViewChange(value: CollectionView) {
        savedState[KEY_VIEW] = value
    }

    val state: StateFlow<CollectionState> =
        // También espera a la vista: así la lista no sale un instante en estantería y luego cambia.
        collectionState(repository.observeList(list).map { entries -> entries.map { it.toItem(json) } }, chosenSort, query)
            .combine(chosenView) { state, _ -> state }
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
        const val KEY_VIEW = "view"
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
    service: CollectionService,
    json: Json,
    savedState: SavedStateHandle,
    settings: AppSettings,
) : CollectionViewModel(CollectionList.LIBRARY, repository, service, json, savedState, settings)

@HiltViewModel
class WishlistViewModel @Inject constructor(
    repository: CollectionRepository,
    service: CollectionService,
    json: Json,
    savedState: SavedStateHandle,
    settings: AppSettings,
    private val exporter: WishlistPdfExporter,
) : CollectionViewModel(CollectionList.WISHLIST, repository, service, json, savedState, settings) {

    private val _export = MutableStateFlow<ExportStep>(ExportStep.Hidden)
    val export: StateFlow<ExportStep> = _export.asStateFlow()

    private val _layout = MutableStateFlow(PdfLayout.LIST)
    val layout: StateFlow<PdfLayout> = _layout.asStateFlow()

    fun startExport() {
        _export.value = ExportStep.Choosing
    }

    fun cancelExport() {
        _export.value = ExportStep.Hidden
    }

    fun onLayoutChange(value: PdfLayout) {
        _layout.value = value
    }

    /** RF-15 «Guardar»: a Descargas, y avisa con el nombre del archivo. */
    fun saveExport() {
        viewModelScope.launch {
            _export.value = ExportStep.Working
            exporting { show(CollectionMessage.ExportSaved(exporter.save(exportRecords(), _layout.value))) }
            _export.value = ExportStep.Hidden
        }
    }

    /** RF-15 «Compartir»: la primera vez, antes el aviso de uso personal de las carátulas. */
    fun shareExport() {
        viewModelScope.launch {
            if (settings.coverShareNoticeAccepted.first()) share() else _export.value = ExportStep.ShareNotice
        }
    }

    fun acceptShareNotice() {
        viewModelScope.launch {
            settings.acceptCoverShareNotice()
            share()
        }
    }

    /** La pantalla ya ha abierto el menú de compartir. */
    fun shareLaunched() {
        _export.value = ExportStep.Hidden
    }

    private suspend fun share() {
        _export.value = ExportStep.Working
        val uri = exporting { exporter.prepareShare(exportRecords(), _layout.value) }
        _export.value = uri?.let { ExportStep.Share(it) } ?: ExportStep.Hidden
    }

    private suspend fun <T> exporting(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
        show(CollectionMessage.ExportFailed)
        null
    }

    /** Todos los discos de la Wishlist en el orden elegido, sin el filtro del buscador (RF-15). */
    private suspend fun exportRecords(): List<PdfRecord> {
        val entries = repository.observeList(CollectionList.WISHLIST).first()
        val barcodes = entries.associate { it.release.id to it.release.storedBarcodes(json) }
        return entries.map { it.toItem(json) }.sortedFor(sort.value).map { item ->
            PdfRecord(
                title = item.title,
                artist = item.artist,
                year = item.year,
                ean = WishlistPdf.ean(barcodes[item.releaseId].orEmpty()),
                coverPath = item.coverPath,
                isVarious = item.isVarious,
            )
        }
    }


    /**
     * RF-09 «Lo tengo»: pasa la edición a la Biblioteca conservando su fecha de alta en la
     * Wishlist y anotando la de paso (T-11). Si ya no estaba en la Wishlist (doble pulsación,
     * o se movió desde la ficha) no hace nada ni avisa.
     */
    fun moveToLibrary(item: CollectionItem) {
        viewModelScope.launch {
            try {
                if (repository.moveToLibrary(item.releaseId)) show(CollectionMessage.MovedToLibrary(item.title))
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                show(CollectionMessage.MoveFailed)
            }
        }
    }
}
