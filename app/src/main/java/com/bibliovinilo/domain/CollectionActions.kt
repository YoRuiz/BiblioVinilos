package com.bibliovinilo.domain

import com.bibliovinilo.domain.catalog.ReleaseDetail

/** Añadir una edición del catálogo a las listas, guardando su instantánea y su portada (RF-05, RF-06, RNF-10). */
interface CollectionActions {
    suspend fun addToLibrary(detail: ReleaseDetail): AddToLibraryResult

    suspend fun addToWishlist(detail: ReleaseDetail): AddToWishlistResult
}
