package com.bibliovinilo.data.catalog.discogs

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// DTO de la API de Discogs (solo endpoints de base de datos, P-12). Campos opcionales:
// Discogs omite muchos según la edición.

@Serializable
data class DiscogsSearchResponse(
    val pagination: DiscogsPagination? = null,
    val results: List<DiscogsSearchResult> = emptyList(),
)

@Serializable
data class DiscogsVersionsResponse(
    val pagination: DiscogsPagination? = null,
    val versions: List<DiscogsVersion> = emptyList(),
)

/** Edición dentro de una obra: sin artista y con el formato en una sola cadena ("LP, Album, Reissue"). */
@Serializable
data class DiscogsVersion(
    val id: Long,
    val title: String = "",
    val label: String? = null,
    val country: String? = null,
    val format: String? = null,
    @SerialName("major_formats") val majorFormats: List<String> = emptyList(),
    val catno: String? = null,
    /** Año como texto; "0" si se desconoce. */
    val released: String? = null,
    val thumb: String? = null,
)

@Serializable
data class DiscogsPagination(val page: Int = 1, val pages: Int = 1, val items: Int = 0)

@Serializable
data class DiscogsSearchResult(
    val id: Long,
    val type: String? = null,
    /** "Artista - Título". */
    val title: String = "",
    /** En la búsqueda el año llega como texto ("2016"). */
    val year: String? = null,
    val country: String? = null,
    val label: List<String> = emptyList(),
    val catno: String? = null,
    val formats: List<DiscogsFormat> = emptyList(),
    val barcode: List<String> = emptyList(),
    val thumb: String? = null,
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("master_id") val masterId: Long? = null,
)

@Serializable
data class DiscogsFormat(
    val name: String = "",
    /** Llega como texto ("1", "2"). */
    val qty: String? = null,
    val text: String? = null,
    val descriptions: List<String> = emptyList(),
)

@Serializable
data class DiscogsRelease(
    val id: Long,
    val title: String = "",
    val artists: List<DiscogsArtist> = emptyList(),
    @SerialName("artists_sort") val artistsSort: String? = null,
    /** 0 cuando no se conoce. */
    val year: Int = 0,
    val country: String? = null,
    val released: String? = null,
    val labels: List<DiscogsLabel> = emptyList(),
    val formats: List<DiscogsFormat> = emptyList(),
    val identifiers: List<DiscogsIdentifier> = emptyList(),
    val genres: List<String> = emptyList(),
    val styles: List<String> = emptyList(),
    val tracklist: List<DiscogsTrack> = emptyList(),
    val extraartists: List<DiscogsArtist> = emptyList(),
    val notes: String? = null,
    val images: List<DiscogsImage> = emptyList(),
    @SerialName("master_id") val masterId: Long? = null,
    val uri: String? = null,
)

@Serializable
data class DiscogsArtist(
    val id: Long? = null,
    val name: String = "",
    val anv: String? = null,
    val join: String? = null,
    val role: String? = null,
    val tracks: String? = null,
)

@Serializable
data class DiscogsLabel(val name: String = "", val catno: String? = null)

@Serializable
data class DiscogsIdentifier(val type: String = "", val value: String = "", val description: String? = null)

@Serializable
data class DiscogsTrack(
    val position: String = "",
    @SerialName("type_") val type: String = "track",
    val title: String = "",
    val duration: String? = null,
)

@Serializable
data class DiscogsImage(
    val type: String = "",
    val uri: String = "",
    val uri150: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)

@Serializable
data class DiscogsMaster(
    val id: Long = 0,
    val year: Int = 0,
)
