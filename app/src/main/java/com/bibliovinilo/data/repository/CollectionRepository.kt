package com.bibliovinilo.data.repository

import androidx.room.withTransaction
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.data.db.CollectionDao
import com.bibliovinilo.data.db.CollectionEntry
import com.bibliovinilo.data.db.CollectionItemEntity
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.CollectionStatusReader
import com.bibliovinilo.domain.ListStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Biblioteca y Wishlist con las reglas de colección R-01…R-04 (especificación §0).
 * Cada operación lee y escribe dentro de una transacción para que la comprobación
 * y el cambio no se intercalen con otra operación.
 */
@Singleton
class CollectionRepository @Inject constructor(
    private val db: BiblioDatabase,
    private val clock: Clock,
) : CollectionStatusReader {
    private val dao: CollectionDao = db.collectionDao()

    fun observeList(list: CollectionList): Flow<List<CollectionEntry>> = dao.observeList(list)

    fun observeCount(list: CollectionList): Flow<Int> = dao.observeCount(list)

    fun observeStatus(releaseId: String): Flow<ListStatus> =
        dao.observeByReleaseId(releaseId).map { it.toStatus() }

    /** Estado de una edición del catálogo (RF-04), esté guardada o no. */
    override fun observeStatus(source: CatalogSourceId, externalId: String): Flow<ListStatus> =
        dao.observeByExternalId(CatalogSource.valueOf(source.name), externalId).map { it.toStatus() }

    /** Un disco guardado (con su edición), o `null` si no está en ninguna lista (RF-10). */
    fun observeEntry(source: CatalogSourceId, externalId: String): Flow<CollectionEntry?> =
        dao.observeEntryByExternalId(CatalogSource.valueOf(source.name), externalId)

    /** RF-05. */
    suspend fun addToLibrary(releaseId: String): AddToLibraryResult = db.withTransaction {
        when (dao.getByReleaseId(releaseId)?.list) {
            null -> {
                dao.insert(newItem(releaseId, CollectionList.LIBRARY))
                AddToLibraryResult.Added
            }
            CollectionList.WISHLIST -> {
                dao.moveWishlistToLibrary(releaseId, clock.millis())
                AddToLibraryResult.MovedFromWishlist
            }
            CollectionList.LIBRARY -> AddToLibraryResult.AlreadyInLibrary
        }
    }

    /** RF-06. */
    suspend fun addToWishlist(releaseId: String): AddToWishlistResult = db.withTransaction {
        when (dao.getByReleaseId(releaseId)?.list) {
            null -> {
                dao.insert(newItem(releaseId, CollectionList.WISHLIST))
                AddToWishlistResult.Added
            }
            CollectionList.LIBRARY -> AddToWishlistResult.AlreadyOwned
            CollectionList.WISHLIST -> AddToWishlistResult.AlreadyInWishlist
        }
    }

    /** RF-09 ("Lo tengo"). Devuelve `false` si la edición no estaba en la Wishlist. */
    suspend fun moveToLibrary(releaseId: String): Boolean =
        dao.moveWishlistToLibrary(releaseId, clock.millis()) > 0

    /**
     * RF-08: quita la edición de su lista y devuelve el elemento quitado para poder
     * deshacer con [undoRemove]. La instantánea de la edición se conserva hasta
     * [ReleaseRepository.purgeOrphans].
     */
    suspend fun remove(releaseId: String): CollectionItemEntity? = db.withTransaction {
        dao.getByReleaseId(releaseId)?.also { dao.delete(it) }
    }

    /** Deshace [remove] restaurando el elemento tal cual (misma lista y fechas). */
    suspend fun undoRemove(removed: CollectionItemEntity) = db.withTransaction {
        if (dao.getByReleaseId(removed.releaseId) == null) dao.insert(removed)
    }

    private fun newItem(releaseId: String, list: CollectionList) = CollectionItemEntity(
        id = UUID.randomUUID().toString(),
        releaseId = releaseId,
        list = list,
        addedAt = clock.millis(),
    )

    private fun CollectionItemEntity?.toStatus(): ListStatus = when (this?.list) {
        null -> ListStatus.NONE
        CollectionList.LIBRARY -> ListStatus.LIBRARY
        CollectionList.WISHLIST -> ListStatus.WISHLIST
    }
}
