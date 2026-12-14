package com.bibliovinilo.data.catalog.musicbrainz

import com.bibliovinilo.domain.catalog.CatalogImage
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.LabelInfo
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseFormat
import com.bibliovinilo.domain.catalog.ReleaseSummary
import com.bibliovinilo.domain.catalog.Track

/** DTO de MusicBrainz y Cover Art Archive → modelos de catálogo. Funciones puras. */
object MusicBrainzMapper {

    /** MBID del artista especial "Various Artists". */
    private const val VARIOUS_ARTISTS_MBID = "89ad4ac3-39f7-470e-963a-56509c546377"
    private const val MAX_GENRES = 5

    fun toSummary(release: MbRelease) = ReleaseSummary(
        source = CatalogSourceId.MUSICBRAINZ,
        externalId = release.id,
        masterId = release.releaseGroup?.id?.ifBlank { null },
        artist = artistDisplay(release.artistCredit),
        title = release.title.trim(),
        year = yearOf(release.date),
        country = release.country?.ifBlank { null },
        label = release.labelInfo.firstNotNullOfOrNull { it.label?.name?.ifBlank { null } },
        catalogNumber = release.labelInfo.firstNotNullOfOrNull { it.catalogNumber?.ifBlank { null } },
        formats = formatsOf(release.media),
        // La búsqueda no dice si hay portada: si no la hay, la URL da 404 y se muestra el marcador.
        thumbUrl = CoverArtArchiveApi.frontThumbUrl(release.id, 250),
        coverUrl = CoverArtArchiveApi.frontThumbUrl(release.id, 500),
    )

    fun toDetail(release: MbRelease, images: List<CaaImage>, rawJson: String) = ReleaseDetail(
        source = CatalogSourceId.MUSICBRAINZ,
        externalId = release.id,
        masterId = release.releaseGroup?.id?.ifBlank { null },
        title = release.title.trim(),
        artistDisplay = artistDisplay(release.artistCredit),
        isVarious = release.artistCredit.size == 1 && release.artistCredit[0].artist?.id == VARIOUS_ARTISTS_MBID,
        year = yearOf(release.date),
        originalYear = release.releaseGroup?.firstReleaseDate?.take(4)?.toIntOrNull(),
        country = release.country?.ifBlank { null },
        released = release.date?.ifBlank { null },
        labels = release.labelInfo.mapNotNull { info ->
            info.label?.name?.ifBlank { null }?.let { LabelInfo(it, info.catalogNumber?.ifBlank { null }) }
        }.distinct(),
        barcodes = listOfNotNull(release.barcode?.trim()?.ifBlank { null }),
        // La API de MusicBrainz no expone matrices ni otros identificadores físicos.
        identifiers = emptyList(),
        formats = formatsOf(release.media),
        genres = genresOf(release),
        styles = emptyList(),
        tracklist = release.media.flatMap { medium ->
            medium.tracks.map { track ->
                Track(
                    position = track.number?.ifBlank { null } ?: track.position?.toString().orEmpty(),
                    title = track.title.trim(),
                    duration = track.length?.let(::formatDuration),
                    type = "track",
                )
            }
        },
        credits = emptyList(),
        notes = release.disambiguation?.ifBlank { null },
        images = images.mapNotNull(::toImage),
        sourceUrl = "https://musicbrainz.org/release/${release.id}",
        rawJson = rawJson,
    )

    /** "Simon & Garfunkel": cada crédito lleva su propia frase de unión. */
    internal fun artistDisplay(credits: List<MbArtistCredit>): String =
        credits.joinToString(separator = "") { it.name + it.joinphrase }.trim()

    internal fun yearOf(date: String?): Int? = date?.take(4)?.toIntOrNull()?.takeIf { it > 0 }

    /** 68000 ms → "1:08". */
    internal fun formatDuration(millis: Long): String {
        val totalSeconds = (millis + 500) / 1000
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }

    /** Un formato por tipo de soporte: 2 × "12\" Vinyl" → ("12\" Vinyl", 2). */
    private fun formatsOf(media: List<MbMedium>): List<ReleaseFormat> =
        media.mapNotNull { it.format?.ifBlank { null } }
            .groupingBy { it }.eachCount()
            .map { (format, count) -> ReleaseFormat(format, count, text = null, descriptions = emptyList()) }

    /** Géneros de la edición o, si no tiene, los más votados de la obra. */
    private fun genresOf(release: MbRelease): List<String> {
        val genres = release.genres.ifEmpty { release.releaseGroup?.genres.orEmpty() }
        return genres.sortedByDescending { it.count }.map { it.name }.distinct().take(MAX_GENRES)
    }

    private fun toImage(image: CaaImage): CatalogImage? {
        val full = image.thumbnails["1200"] ?: image.thumbnails["large"] ?: image.image
        if (full.isBlank()) return null
        return CatalogImage(
            type = if (image.front) "primary" else "secondary",
            url = https(full),
            thumbUrl = (image.thumbnails["250"] ?: image.thumbnails["small"])?.let(::https),
            width = null,
            height = null,
        )
    }

    /** Cover Art Archive devuelve URL `http://`; Android bloquea el tráfico sin cifrar. */
    internal fun https(url: String): String =
        if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
}
