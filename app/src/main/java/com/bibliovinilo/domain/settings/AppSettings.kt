package com.bibliovinilo.domain.settings

import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import kotlinx.coroutines.flow.Flow

/** Ajustes de la app guardados en el móvil (RF-13). */
interface AppSettings {
    /** Orden con el que se abren la Biblioteca y la Wishlist; por artista si no se ha elegido. */
    val defaultSort: Flow<CollectionSort>

    /** Vista con la que se abren; estantería si no se ha elegido. */
    val defaultView: Flow<CollectionView>

    /** Ya se ha aceptado el aviso de uso personal de las carátulas al compartir el PDF (RF-15). */
    val coverShareNoticeAccepted: Flow<Boolean>

    suspend fun acceptCoverShareNotice()

    suspend fun setDefaultSort(sort: CollectionSort)

    suspend fun setDefaultView(view: CollectionView)
}
