package com.bibliovinilo.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Pertenencia de una edición a la Biblioteca o a la Wishlist.
 *
 * `UNIQUE(release_id)` garantiza R-01 (una sola copia) y R-03 (una sola lista).
 * R-04 se cumple porque cada edición es una fila distinta de `release`.
 * La restricción `CHECK (list IN …)` del plan la garantiza el tipo [CollectionList]
 * (Room no permite declarar CHECK en entidades).
 */
@Entity(
    tableName = "collection_item",
    foreignKeys = [
        ForeignKey(
            entity = ReleaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["release_id"],
        ),
    ],
    indices = [
        Index(value = ["release_id"], unique = true),
        Index(value = ["list"]),
    ],
)
data class CollectionItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "release_id") val releaseId: String,
    val list: CollectionList,
    @ColumnInfo(name = "added_at") val addedAt: Long,
    @ColumnInfo(name = "moved_to_library_at") val movedToLibraryAt: Long? = null,
    val note: String? = null,
)
