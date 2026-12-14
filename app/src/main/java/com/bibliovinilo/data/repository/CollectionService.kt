package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.images.CoverStore
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.CollectionActions
import com.bibliovinilo.domain.catalog.ReleaseDetail
import kotlinx.serialization.json.Json
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Alta de ediciones del catálogo en la Biblioteca o la Wishlist (T-41):
 * 1. guarda la instantánea de la edición, o reutiliza la que ya hubiera (P-04);
 * 2. descarga su portada si aún no está guardada (RNF-10);
 * 3. aplica las reglas de colección R-01…R-04 de [CollectionRepository].
 */
@Singleton
class CollectionService @Inject constructor(
    private val releases: ReleaseRepository,
    private val collection: CollectionRepository,
    private val covers: CoverStore,
    private val json: Json,
    private val clock: Clock,
) : CollectionActions {

    override suspend fun addToLibrary(detail: ReleaseDetail): AddToLibraryResult =
        collection.addToLibrary(saveWithCover(detail))

    override suspend fun addToWishlist(detail: ReleaseDetail): AddToWishlistResult =
        collection.addToWishlist(saveWithCover(detail))

    /**
     * Borra las instantáneas que ya no están en ninguna lista y sus portadas (ADR-005).
     * Llamar solo cuando no quede un «Deshacer» pendiente (RF-08).
     */
    suspend fun purgeOrphans(): Int {
        val orphans = releases.purgeOrphans()
        orphans.forEach { covers.delete(it.id) }
        return orphans.size
    }

    private suspend fun saveWithCover(detail: ReleaseDetail): String {
        val existing = releases.findByExternalId(CatalogSource.valueOf(detail.source.name), detail.externalId)
        val id = existing?.id ?: releases.saveSnapshot(detail.toSnapshot(json, clock.millis()))
        if (existing?.coverLocalPath == null) {
            detail.coverUrl()?.let { url -> covers.download(id, url) }?.let { path -> releases.setCoverPath(id, path) }
        }
        return id
    }
}
