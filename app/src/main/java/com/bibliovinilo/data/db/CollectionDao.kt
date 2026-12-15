package com.bibliovinilo.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    /**
     * Falla con una violación de restricción si la edición ya está en alguna lista
     * (R-01, R-03) o si la edición no existe (clave foránea).
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: CollectionItemEntity)

    @Delete
    suspend fun delete(item: CollectionItemEntity)

    @Query("SELECT * FROM collection_item WHERE release_id = :releaseId")
    suspend fun getByReleaseId(releaseId: String): CollectionItemEntity?

    /** Estado de una edición en las listas, para la ficha (RF-04: "En tu biblioteca"…). */
    @Query("SELECT * FROM collection_item WHERE release_id = :releaseId")
    fun observeByReleaseId(releaseId: String): Flow<CollectionItemEntity?>

    /** Lo mismo, a partir de la edición del catálogo que muestra la ficha antes de guardarse. */
    @Query(
        "SELECT collection_item.* FROM collection_item JOIN release ON release.id = collection_item.release_id " +
            "WHERE release.source = :source AND release.external_id = :externalId",
    )
    fun observeByExternalId(source: CatalogSource, externalId: String): Flow<CollectionItemEntity?>

    /** Un disco guardado con su edición, a partir de la edición del catálogo (visor 3D, RF-10). */
    @Transaction
    @Query(
        "SELECT collection_item.* FROM collection_item JOIN release ON release.id = collection_item.release_id " +
            "WHERE release.source = :source AND release.external_id = :externalId",
    )
    fun observeEntryByExternalId(source: CatalogSource, externalId: String): Flow<CollectionEntry?>

    /** Lista completa con sus ediciones; el orden y la agrupación se aplican en dominio (T-12). */
    @Transaction
    @Query("SELECT * FROM collection_item WHERE list = :list")
    fun observeList(list: CollectionList): Flow<List<CollectionEntry>>

    @Query("SELECT COUNT(*) FROM collection_item WHERE list = :list")
    fun observeCount(list: CollectionList): Flow<Int>

    /**
     * RF-09: pasa una edición de la Wishlist a la Biblioteca conservando `added_at`
     * y registrando la fecha del paso. Devuelve las filas afectadas (0 si no estaba en la Wishlist).
     */
    @Query(
        """
        UPDATE collection_item
        SET list = 'library', moved_to_library_at = :movedAt
        WHERE release_id = :releaseId AND list = 'wishlist'
        """,
    )
    suspend fun moveWishlistToLibrary(releaseId: String, movedAt: Long): Int
}
