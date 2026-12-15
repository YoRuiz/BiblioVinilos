package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.ReleaseEntity
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseFormat
import com.bibliovinilo.domain.catalog.extractParticularities
import com.bibliovinilo.domain.catalog.parseVinylColor
import com.bibliovinilo.domain.sort.SortKeys
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/*
 * Forma de las columnas `*_json` de `release` (plan técnico §4). Son clases propias y
 * estables, no los modelos de dominio, para que un cambio en el dominio no rompa lo guardado.
 */

@Serializable
data class StoredLabel(val name: String, val catno: String? = null)

@Serializable
data class StoredFormat(
    val name: String,
    val quantity: Int? = null,
    val text: String? = null,
    val descriptions: List<String> = emptyList(),
)

@Serializable
data class StoredTrack(val position: String, val title: String, val duration: String? = null, val type: String = "track")

@Serializable
data class StoredCredit(val name: String, val role: String, val tracks: String? = null)

@Serializable
data class StoredImage(val type: String, val url: String, val thumbUrl: String? = null)

/**
 * Instantánea de una edición del catálogo tal como se guarda al añadirla a una lista (P-04,
 * RF-05). El `id` queda vacío: lo asigna [ReleaseRepository.saveSnapshot]. Las rutas locales
 * de imagen se rellenan después de descargarlas.
 */
fun ReleaseDetail.toSnapshot(json: Json, fetchedAt: Long): ReleaseEntity {
    val color = parseVinylColor(formats)
    val strings = ListSerializer(String.serializer())
    return ReleaseEntity(
        id = "",
        source = CatalogSource.valueOf(source.name),
        externalId = externalId,
        masterId = masterId,
        title = title,
        artistDisplay = artistDisplay,
        artistSort = SortKeys.artistSortKey(artistDisplay, isVarious),
        isVarious = isVarious,
        year = year,
        originalYear = originalYear,
        country = country,
        labelsJson = json.encodeToString(ListSerializer(StoredLabel.serializer()), labels.map { StoredLabel(it.name, it.catalogNumber) }),
        barcodesJson = json.encodeToString(strings, barcodes),
        formatJson = json.encodeToString(
            ListSerializer(StoredFormat.serializer()),
            formats.map { StoredFormat(it.name, it.quantity, it.text, it.descriptions) },
        ),
        vinylColor = color.code,
        vinylColorHex = color.hex,
        particularitiesJson = json.encodeToString(strings, extractParticularities(formats, notes)),
        titleSort = SortKeys.titleSortKey(title),
        genresJson = json.encodeToString(strings, genres),
        stylesJson = json.encodeToString(strings, styles),
        tracklistJson = json.encodeToString(
            ListSerializer(StoredTrack.serializer()),
            tracklist.map { StoredTrack(it.position, it.title, it.duration, it.type) },
        ),
        creditsJson = json.encodeToString(ListSerializer(StoredCredit.serializer()), credits.map { StoredCredit(it.name, it.role, it.tracks) }),
        notes = notes,
        imagesJson = json.encodeToString(ListSerializer(StoredImage.serializer()), images.map { StoredImage(it.type, it.url, it.thumbUrl) }),
        rawJson = rawJson,
        fetchedAt = fetchedAt,
    )
}

/** Portada de la edición: la imagen principal o, si no la hay, la primera. */
fun ReleaseDetail.coverUrl(): String? = (images.firstOrNull { it.type == "primary" } ?: images.firstOrNull())?.url

/** Formatos guardados en la instantánea; vacío si no hay o no se pueden leer. */
fun ReleaseEntity.storedFormats(json: Json): List<ReleaseFormat> {
    val stored = formatJson ?: return emptyList()
    return try {
        json.decodeFromString(ListSerializer(StoredFormat.serializer()), stored)
            .map { ReleaseFormat(it.name, it.quantity, it.text, it.descriptions) }
    } catch (@Suppress("SwallowedException") e: IllegalArgumentException) {
        // Instantánea antigua o dañada: el visor sigue con un disco.
        emptyList()
    }
}

/** Códigos de barras guardados en la instantánea; vacío si no hay o no se pueden leer. */
fun ReleaseEntity.storedBarcodes(json: Json): List<String> {
    val stored = barcodesJson ?: return emptyList()
    return try {
        json.decodeFromString(ListSerializer(String.serializer()), stored)
    } catch (@Suppress("SwallowedException") e: IllegalArgumentException) {
        emptyList()
    }
}
