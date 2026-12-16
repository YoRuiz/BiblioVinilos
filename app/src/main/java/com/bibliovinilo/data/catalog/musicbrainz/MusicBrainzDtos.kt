package com.bibliovinilo.data.catalog.musicbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// DTO de la API JSON de MusicBrainz (ws/2) y de Cover Art Archive. Todo opcional.

@Serializable
data class MbSearchResponse(
    val count: Int = 0,
    val releases: List<MbRelease> = emptyList(),
)

@Serializable
data class MbBrowseResponse(
    @SerialName("release-count") val releaseCount: Int = 0,
    @SerialName("release-offset") val releaseOffset: Int = 0,
    val releases: List<MbRelease> = emptyList(),
)

@Serializable
data class MbRelease(
    val id: String,
    val title: String = "",
    /** "2016-11-04", "2013" o ausente. */
    val date: String? = null,
    val country: String? = null,
    val barcode: String? = null,
    val disambiguation: String? = null,
    @SerialName("artist-credit") val artistCredit: List<MbArtistCredit> = emptyList(),
    @SerialName("label-info") val labelInfo: List<MbLabelInfo> = emptyList(),
    @SerialName("release-group") val releaseGroup: MbReleaseGroup? = null,
    val media: List<MbMedium> = emptyList(),
    val genres: List<MbGenre> = emptyList(),
    /** Con `inc=url-rels`: enlaces externos de la edición (Spotify, Discogs…). */
    val relations: List<MbRelation> = emptyList(),
)

@Serializable
data class MbRelation(
    val url: MbUrl? = null,
    val release: MbRelease? = null,
    @SerialName("release_group") val releaseGroup: MbReleaseGroup? = null,
)

@Serializable
data class MbUrl(val resource: String = "")

@Serializable
data class MbUrlLookup(val relations: List<MbRelation> = emptyList())

@Serializable
data class MbReleaseGroupSearchResponse(
    @SerialName("release-groups") val releaseGroups: List<MbReleaseGroup> = emptyList(),
)

@Serializable
data class MbArtistCredit(
    val name: String = "",
    val joinphrase: String = "",
    val artist: MbArtist? = null,
)

@Serializable
data class MbArtist(val id: String = "", val name: String = "")

@Serializable
data class MbLabelInfo(
    @SerialName("catalog-number") val catalogNumber: String? = null,
    val label: MbLabel? = null,
)

@Serializable
data class MbLabel(val name: String = "")

@Serializable
data class MbReleaseGroup(
    val id: String = "",
    val title: String = "",
    @SerialName("artist-credit") val artistCredit: List<MbArtistCredit> = emptyList(),
    @SerialName("primary-type") val primaryType: String? = null,
    @SerialName("first-release-date") val firstReleaseDate: String? = null,
    val genres: List<MbGenre> = emptyList(),
)

@Serializable
data class MbMedium(
    /** "12\" Vinyl", "7\" Vinyl", "CD"… */
    val format: String? = null,
    @SerialName("track-count") val trackCount: Int? = null,
    val tracks: List<MbTrack> = emptyList(),
)

@Serializable
data class MbTrack(
    /** Posición impresa: "A1", "B2"… */
    val number: String? = null,
    val position: Int? = null,
    val title: String = "",
    /** Milisegundos. */
    val length: Long? = null,
)

@Serializable
data class MbGenre(val name: String = "", val count: Int = 0)

@Serializable
data class CaaResponse(val images: List<CaaImage> = emptyList())

@Serializable
data class CaaImage(
    val front: Boolean = false,
    val back: Boolean = false,
    val types: List<String> = emptyList(),
    val image: String = "",
    val thumbnails: Map<String, String> = emptyMap(),
)
