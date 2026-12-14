package com.bibliovinilo.data.db

import androidx.room.Embedded
import androidx.room.Relation

/** Un elemento de una lista junto con la instantánea de su edición. */
data class CollectionEntry(
    @Embedded val item: CollectionItemEntity,
    @Relation(parentColumn = "release_id", entityColumn = "id")
    val release: ReleaseEntity,
)
