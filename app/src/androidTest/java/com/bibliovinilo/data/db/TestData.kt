package com.bibliovinilo.data.db

/** Datos de prueba mínimos para los tests de BD. */
internal object TestData {
    fun release(
        id: String,
        externalId: String = "ext-$id",
        source: CatalogSource = CatalogSource.DISCOGS,
        masterId: String? = null,
        title: String = "Título $id",
    ) = ReleaseEntity(
        id = id,
        source = source,
        externalId = externalId,
        masterId = masterId,
        title = title,
        artistDisplay = "Artista",
        artistSort = "artista",
        titleSort = title.lowercase(),
        fetchedAt = 1_000L,
    )

    fun item(id: String, releaseId: String, list: CollectionList, addedAt: Long = 2_000L) =
        CollectionItemEntity(id = id, releaseId = releaseId, list = list, addedAt = addedAt)
}
