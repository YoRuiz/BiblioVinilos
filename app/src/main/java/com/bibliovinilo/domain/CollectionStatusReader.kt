package com.bibliovinilo.domain

import com.bibliovinilo.domain.catalog.CatalogSourceId
import kotlinx.coroutines.flow.Flow

/** Consulta si una edición del catálogo ya está en la Biblioteca o en la Wishlist (RF-04). */
fun interface CollectionStatusReader {
    fun observeStatus(source: CatalogSourceId, externalId: String): Flow<ListStatus>
}
