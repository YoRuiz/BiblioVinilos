package com.bibliovinilo.ui.collection

import com.bibliovinilo.data.db.CollectionEntry
import com.bibliovinilo.data.repository.StoredImage
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.sort.Section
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
    /** Color del vinilo que asoma en la estantería (§5); negro si no se conoce. */
    val vinyl: VinylColor = VinylColor.BLACK,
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
        vinyl = VinylColor.fromStored(release.vinylColor, release.vinylColorHex),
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

/** Una balda de la estantería: hasta [columns] discos de la misma sección. */
data class Shelf(val key: String, val items: List<CollectionItem>)

/**
 * Reparte cada sección en baldas de [columns] discos (RF-07, §5). Una sección nueva empieza
 * siempre en una balda nueva, bajo su cabecera.
 */
fun Section<CollectionItem>.shelves(columns: Int): List<Shelf> {
    require(columns > 0) { "columns debe ser positivo" }
    return items.chunked(columns).map { Shelf(key = "shelf-${it.first().releaseId}", items = it) }
}
