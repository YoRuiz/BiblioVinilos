package com.bibliovinilo.ui.collection

import com.bibliovinilo.data.db.CollectionEntry
import com.bibliovinilo.data.repository.StoredImage
import com.bibliovinilo.domain.sort.SortKeys
import com.bibliovinilo.domain.sort.Sortable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Un disco de la Biblioteca o la Wishlist tal como lo muestra la lista compacta (RF-07). */
data class CollectionItem(
    val releaseId: String,
    val externalId: String,
    val artist: String,
    val isVarious: Boolean,
    val title: String,
    override val year: Int?,
    /** Portada guardada en el dispositivo (RNF-10). */
    val coverPath: String?,
    /** Miniatura del catálogo, solo si no hay portada local (necesita conexión). */
    val thumbUrl: String?,
    override val artistSortKey: String,
    override val titleSortKey: String,
    /** Texto normalizado para el filtro: artista, título y año. */
    val searchText: String,
) : Sortable

fun CollectionEntry.toItem(json: Json): CollectionItem {
    val release = release
    val thumb = if (release.coverLocalPath != null) {
        null
    } else {
        release.imagesJson?.let { runCatching { json.decodeFromString(ListSerializer(StoredImage.serializer()), it) }.getOrNull() }
            ?.let { images -> (images.firstOrNull { it.type == "primary" } ?: images.firstOrNull()) }
            ?.let { it.thumbUrl ?: it.url }
    }
    val artist = SortKeys.stripDisambiguation(release.artistDisplay)
    return CollectionItem(
        releaseId = release.id,
        externalId = release.externalId,
        artist = artist,
        isVarious = release.isVarious,
        title = release.title,
        year = release.year,
        coverPath = release.coverLocalPath,
        thumbUrl = thumb,
        artistSortKey = release.artistSort,
        titleSortKey = release.titleSort,
        searchText = SortKeys.normalize(listOfNotNull(artist, release.title, release.year?.toString()).joinToString(" ")),
    )
}

/**
 * Filtro de texto de la colección (RF-07): todas las palabras deben aparecer en el artista,
 * el título o el año, sin distinguir mayúsculas ni acentos ("camaron isla" encuentra
 * "Camarón de la Isla").
 */
fun List<CollectionItem>.filteredBy(query: String): List<CollectionItem> {
    val words = SortKeys.normalize(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return this
    return filter { item -> words.all { it in item.searchText } }
}
