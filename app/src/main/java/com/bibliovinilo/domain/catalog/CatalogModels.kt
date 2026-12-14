package com.bibliovinilo.domain.catalog

/** Fuente de los datos de catálogo (RF-04: "Ver en Discogs/MusicBrainz"). */
enum class CatalogSourceId { DISCOGS, MUSICBRAINZ }

/** Formato tal como lo describe el catálogo: "Vinyl", qty 1, "180g, Gatefold", [LP, Album…]. */
data class ReleaseFormat(
    val name: String,
    val quantity: Int?,
    val text: String?,
    val descriptions: List<String>,
)

data class LabelInfo(val name: String, val catalogNumber: String?)

/** Candidata de un resultado de búsqueda (RF-02: miniatura, país, año, sello, n.º de catálogo, particularidades). */
data class ReleaseSummary(
    val source: CatalogSourceId,
    val externalId: String,
    val masterId: String?,
    val artist: String,
    val title: String,
    val year: Int?,
    val country: String?,
    val label: String?,
    val catalogNumber: String?,
    val formats: List<ReleaseFormat>,
    val thumbUrl: String?,
    val coverUrl: String?,
)

data class Identifier(val type: String, val value: String, val description: String?)

data class Track(
    val position: String,
    val title: String,
    val duration: String?,
    /** "track", "heading" o "index" (Discogs). */
    val type: String,
)

data class Credit(val name: String, val role: String, val tracks: String?)

data class CatalogImage(
    /** "primary" o "secondary" (Discogs). */
    val type: String,
    val url: String,
    val thumbUrl: String?,
    val width: Int?,
    val height: Int?,
)

/** Ficha completa de una edición (RF-04). */
data class ReleaseDetail(
    val source: CatalogSourceId,
    val externalId: String,
    val masterId: String?,
    val title: String,
    val artistDisplay: String,
    val isVarious: Boolean,
    val year: Int?,
    /** Año de la primera edición de la obra (master de Discogs, release group de MusicBrainz). */
    val originalYear: Int? = null,
    val country: String?,
    val released: String?,
    val labels: List<LabelInfo>,
    val barcodes: List<String>,
    val identifiers: List<Identifier>,
    val formats: List<ReleaseFormat>,
    val genres: List<String>,
    val styles: List<String>,
    val tracklist: List<Track>,
    val credits: List<Credit>,
    val notes: String?,
    val images: List<CatalogImage>,
    /** Página pública de la edición en la fuente. */
    val sourceUrl: String?,
    /** Respuesta original, para guardarla en `raw_json` y poder reprocesarla (P-04). */
    val rawJson: String,
)
