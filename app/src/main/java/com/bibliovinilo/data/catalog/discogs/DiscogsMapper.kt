package com.bibliovinilo.data.catalog.discogs

import com.bibliovinilo.domain.catalog.CatalogImage
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.Credit
import com.bibliovinilo.domain.catalog.Identifier
import com.bibliovinilo.domain.catalog.LabelInfo
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseFormat
import com.bibliovinilo.domain.catalog.ReleaseSummary
import com.bibliovinilo.domain.catalog.Track
import com.bibliovinilo.domain.sort.SortKeys

/** DTO de Discogs → modelos de catálogo del dominio. Funciones puras, testeadas con fixtures. */
object DiscogsMapper {

    /** Id del artista "Various" en Discogs. */
    private const val VARIOUS_ARTIST_ID = 194L

    fun toSummary(result: DiscogsSearchResult): ReleaseSummary {
        val (artist, title) = splitArtistTitle(result.title)
        return ReleaseSummary(
            source = CatalogSourceId.DISCOGS,
            externalId = result.id.toString(),
            masterId = result.masterId?.takeIf { it > 0 }?.toString(),
            artist = artist,
            title = title,
            year = result.year?.trim()?.toIntOrNull()?.takeIf { it > 0 },
            country = result.country?.ifBlank { null },
            // La búsqueda mezcla sellos y compañías: el primero es el sello principal.
            label = result.label.firstOrNull()?.ifBlank { null },
            catalogNumber = result.catno?.ifBlank { null },
            formats = result.formats.map(::toFormat),
            thumbUrl = result.thumb?.ifBlank { null },
            coverUrl = result.coverImage?.ifBlank { null },
        )
    }

    /** Edición de una obra; el artista lo pone la pantalla de la obra, que ya lo conoce. */
    fun toSummary(version: DiscogsVersion, masterId: String): ReleaseSummary = ReleaseSummary(
        source = CatalogSourceId.DISCOGS,
        externalId = version.id.toString(),
        masterId = masterId,
        artist = "",
        title = version.title.trim(),
        year = version.released?.trim()?.take(4)?.toIntOrNull()?.takeIf { it > 0 },
        country = version.country?.ifBlank { null },
        label = version.label?.ifBlank { null },
        catalogNumber = version.catno?.ifBlank { null },
        formats = listOf(
            ReleaseFormat(
                name = version.majorFormats.firstOrNull() ?: "Vinyl",
                quantity = null,
                text = null,
                descriptions = version.format.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() },
            ),
        ),
        thumbUrl = version.thumb?.ifBlank { null },
        coverUrl = null,
    )

    fun toDetail(release: DiscogsRelease, rawJson: String): ReleaseDetail = ReleaseDetail(
        source = CatalogSourceId.DISCOGS,
        externalId = release.id.toString(),
        masterId = release.masterId?.takeIf { it > 0 }?.toString(),
        title = release.title.trim(),
        artistDisplay = artistDisplay(release.artists),
        isVarious = release.artists.size == 1 &&
            (release.artists[0].id == VARIOUS_ARTIST_ID || release.artists[0].name == "Various"),
        year = release.year.takeIf { it > 0 },
        country = release.country?.ifBlank { null },
        released = release.released?.ifBlank { null },
        labels = release.labels
            .map { LabelInfo(it.name.trim(), it.catno?.trim()?.takeUnless { c -> c.isBlank() || c == "none" }) }
            .distinct(),
        barcodes = release.identifiers
            .filter { it.type.equals("Barcode", ignoreCase = true) }
            .map { it.value.trim() }
            // Discogs repite el código con y sin espacios ("5 099902 987613"): uno por número, el compacto.
            .groupBy { code -> code.filter(Char::isLetterOrDigit) }
            .map { (_, same) -> same.minBy { it.length } },
        identifiers = release.identifiers.map {
            Identifier(it.type, it.value.trim(), it.description?.ifBlank { null })
        },
        formats = release.formats.map(::toFormat),
        genres = release.genres,
        styles = release.styles,
        tracklist = release.tracklist.map {
            Track(it.position.trim(), it.title.trim(), it.duration?.ifBlank { null }, it.type)
        },
        credits = release.extraartists.map {
            Credit(
                name = SortKeys.stripDisambiguation(it.name),
                role = it.role.orEmpty().trim(),
                tracks = it.tracks?.ifBlank { null },
            )
        },
        notes = release.notes?.trim()?.ifBlank { null },
        images = release.images.filter { it.uri.isNotBlank() }.map {
            CatalogImage(it.type, it.uri, it.uri150?.ifBlank { null }, it.width, it.height)
        },
        sourceUrl = release.uri?.ifBlank { null },
        rawJson = rawJson,
    )

    /** "Pink Floyd - The Dark Side Of The Moon" → ("Pink Floyd", "The Dark Side Of The Moon"). */
    internal fun splitArtistTitle(combined: String): Pair<String, String> {
        val separator = combined.indexOf(" - ")
        if (separator < 0) return "" to combined.trim()
        val artist = SortKeys.stripDisambiguation(combined.substring(0, separator))
        return artist to combined.substring(separator + 3).trim()
    }

    /** Une los artistas con los conectores de Discogs: "A & B", "A Feat. B", "A, B". */
    internal fun artistDisplay(artists: List<DiscogsArtist>): String = buildString {
        artists.forEachIndexed { index, artist ->
            append(SortKeys.stripDisambiguation(artist.name))
            if (index < artists.lastIndex) {
                val join = artist.join?.trim().orEmpty()
                append(
                    when (join) {
                        "", "," -> ", "
                        else -> " $join "
                    },
                )
            }
        }
    }

    private fun toFormat(format: DiscogsFormat) = ReleaseFormat(
        name = format.name.trim(),
        quantity = format.qty?.trim()?.toIntOrNull(),
        text = format.text?.trim()?.ifBlank { null },
        descriptions = format.descriptions,
    )
}
