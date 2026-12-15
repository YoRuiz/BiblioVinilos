package com.bibliovinilo.domain

import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail

/** Disco borrado de una lista desde su ficha, para deshacer o confirmar el borrado (RF-08). */
data class RemovedRelease(val releaseId: String, val from: ListStatus)

/**
 * Añadir una edición del catálogo a las listas, guardando su instantánea y su portada
 * (RF-05, RF-06, RNF-10), y borrarla desde su ficha (RF-08).
 */
interface CollectionActions {
    suspend fun addToLibrary(detail: ReleaseDetail): AddToLibraryResult

    suspend fun addToWishlist(detail: ReleaseDetail): AddToWishlistResult

    /** Quita la edición de la lista en la que esté; `null` si no estaba en ninguna. */
    suspend fun remove(source: CatalogSourceId, externalId: String): RemovedRelease?

    /** «Deshacer»: vuelve a la misma lista con sus fechas. */
    suspend fun undoRemove(removed: RemovedRelease)

    /** Ha pasado el plazo para deshacer: el borrado es definitivo. */
    suspend fun commitRemoval(removed: RemovedRelease)
}
