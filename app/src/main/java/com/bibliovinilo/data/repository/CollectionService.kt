package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.CollectionItemEntity
import com.bibliovinilo.data.images.CoverStore
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.CollectionActions
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.RemovedRelease
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.domain.catalog.ReleaseDetail
import kotlinx.serialization.json.Json
import java.time.Clock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    /** Ediciones borradas cuyo «Deshacer» sigue disponible: no se purgan todavía. */
    private val awaitingUndo = mutableSetOf<String>()
    private val undoLock = Mutex()

    /**
     * RF-08: quita la edición de su lista. La instantánea y la portada se conservan hasta que
     * se confirme con [commitRemoval] o se deshaga con [undoRemove].
     */
    suspend fun remove(releaseId: String): CollectionItemEntity? =
        collection.remove(releaseId)?.also { undoLock.withLock { awaitingUndo += releaseId } }

    /** «Deshacer»: vuelve a la misma lista con sus fechas. */
    suspend fun undoRemove(removed: CollectionItemEntity) {
        collection.undoRemove(removed)
        settle(removed.releaseId)
    }

    /** Ha pasado el plazo para deshacer. */
    suspend fun commitRemoval(releaseId: String) = settle(releaseId)

    /** Lo borrado desde la ficha, por edición, hasta que se deshaga o se confirme. */
    private val removedFromSheet = mutableMapOf<String, CollectionItemEntity>()

    override suspend fun remove(source: CatalogSourceId, externalId: String): RemovedRelease? {
        val release = releases.findByExternalId(CatalogSource.valueOf(source.name), externalId) ?: return null
        val removed = remove(release.id) ?: return null
        undoLock.withLock { removedFromSheet[release.id] = removed }
        val from = if (removed.list == CollectionList.LIBRARY) ListStatus.LIBRARY else ListStatus.WISHLIST
        return RemovedRelease(release.id, from)
    }

    override suspend fun undoRemove(removed: RemovedRelease) {
        val item = undoLock.withLock { removedFromSheet.remove(removed.releaseId) } ?: return
        undoRemove(item)
    }

    override suspend fun commitRemoval(removed: RemovedRelease) {
        undoLock.withLock { removedFromSheet.remove(removed.releaseId) }
        commitRemoval(removed.releaseId)
    }

    /** Cuando no queda ningún «Deshacer» pendiente, borra lo que ya no está en ninguna lista. */
    private suspend fun settle(releaseId: String) {
        val purge = undoLock.withLock {
            awaitingUndo -= releaseId
            awaitingUndo.isEmpty()
        }
        if (purge) purgeOrphans()
    }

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
