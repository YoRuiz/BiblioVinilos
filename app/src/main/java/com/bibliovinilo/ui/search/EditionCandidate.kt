package com.bibliovinilo.ui.search

import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.ReleaseSummary
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.domain.catalog.extractParticularities
import com.bibliovinilo.domain.catalog.countryLabel
import com.bibliovinilo.domain.catalog.parseVinylColor

/** Una edición candidata tal como se muestra en el selector (RF-02). */
data class EditionCandidate(
    val externalId: String,
    /** Obra a la que pertenece, para ver sus otras ediciones (RF-03); `null` si el catálogo no la indica. */
    val workId: String?,
    val artist: String,
    val title: String,
    /** "UK · 2016 · Pink Floyd Records · PFRLP8". */
    val details: String,
    /** Las particularidades más llamativas, color primero (RF-02: "p. ej. color"). */
    val highlights: List<String>,
    /** Color del vinilo para la marca junto a las particularidades; `null` si es negro normal. */
    val vinylHex: String?,
    val thumbUrl: String?,
)

private const val MAX_HIGHLIGHTS = 3

fun ReleaseSummary.toCandidate(): EditionCandidate {
    val color = parseVinylColor(formats)
    return EditionCandidate(
        externalId = externalId,
        workId = masterId,
        artist = artist,
        title = title,
        details = listOfNotNull(countryLabel(country), year?.toString(), label, catalogNumber).joinToString(" · "),
        highlights = extractParticularities(formats, notes = null).take(MAX_HIGHLIGHTS),
        vinylHex = color.hex.takeUnless { color.isDefaultBlack || color.finish == VinylFinish.PICTURE },
        thumbUrl = thumbUrl ?: coverUrl,
    )
}

/** Por qué no se pudo consultar el catálogo; cada caso tiene su mensaje (P-03). */
enum class SearchFailure { OFFLINE, BUSY, UNAUTHORIZED, UNAVAILABLE }

fun CatalogException.toFailure(): SearchFailure = when (this) {
    is CatalogException.Network -> SearchFailure.OFFLINE
    is CatalogException.RateLimited -> SearchFailure.BUSY
    is CatalogException.Unauthorized -> SearchFailure.UNAUTHORIZED
    is CatalogException.NotFound, is CatalogException.Server, is CatalogException.InvalidResponse -> SearchFailure.UNAVAILABLE
}
