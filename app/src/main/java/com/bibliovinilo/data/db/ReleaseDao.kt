package com.bibliovinilo.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ReleaseDao {

    /** Falla si ya existe la misma edición de la misma fuente (UNIQUE source + external_id). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(release: ReleaseEntity)

    @Update
    suspend fun update(release: ReleaseEntity)

    @Delete
    suspend fun delete(release: ReleaseEntity)

    @Query("SELECT * FROM release WHERE id = :id")
    suspend fun getById(id: String): ReleaseEntity?

    @Query("SELECT * FROM release WHERE source = :source AND external_id = :externalId")
    suspend fun findByExternalId(source: CatalogSource, externalId: String): ReleaseEntity?

    /** Ediciones que ya no están en ninguna lista (para limpiarlas tras un borrado definitivo). */
    @Query("SELECT * FROM release WHERE id NOT IN (SELECT release_id FROM collection_item)")
    suspend fun getOrphans(): List<ReleaseEntity>
}
