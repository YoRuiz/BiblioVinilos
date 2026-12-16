package com.bibliovinilo.data.catalog.musicbrainz

import com.bibliovinilo.data.catalog.catalogCall
import com.bibliovinilo.domain.catalog.Barcodes
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.spotify.SpotifyAlbumFinder
import com.bibliovinilo.domain.spotify.SpotifyLink
import com.bibliovinilo.domain.spotify.SpotifyMatching
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enlace de Spotify de una edición a partir de MusicBrainz, sin la API de Spotify (RF-11, ADR-009).
 *
 * Primero se busca el álbum (release group) y después el primer enlace `open.spotify.com/album/…`
 * de cualquiera de sus ediciones: MusicBrainz suele guardarlo en la digital, no en la de vinilo.
 * Cada paso es una petición; el cliente ya respeta el límite de 1 por segundo.
 */
@Singleton
class MusicBrainzSpotifyFinder @Inject constructor(
    private val api: MusicBrainzApi,
) : SpotifyAlbumFinder {

    override suspend fun findAlbum(detail: ReleaseDetail): SpotifyLink.Album? {
        val group = releaseGroupOf(detail) ?: return null
        return albumIn(group)
    }

    /** El álbum en el orden de RF-11: propio, enlace a Discogs, código de barras, artista y título. */
    internal suspend fun releaseGroupOf(detail: ReleaseDetail): String? {
        if (detail.source == CatalogSourceId.MUSICBRAINZ) {
            return detail.masterId ?: catalogCall { api.lookupReleaseGroup(detail.externalId) }.releaseGroup?.id?.ifBlank { null }
        }
        detail.masterId?.let { master -> groupLinkedTo("$DISCOGS/master/$master")?.let { return it } }
        groupLinkedTo("$DISCOGS/release/${detail.externalId}")?.let { return it }
        byBarcode(detail.barcodes)?.let { return it }
        return byArtistAndTitle(detail)
    }

    /** Release group enlazado a esa página de Discogs, directamente o a través de una edición. */
    private suspend fun groupLinkedTo(discogsUrl: String): String? {
        val relations = notFoundAsNull { api.lookupUrl(discogsUrl) }?.relations ?: return null
        relations.firstNotNullOfOrNull { it.releaseGroup?.id?.ifBlank { null } }?.let { return it }
        val release = relations.firstNotNullOfOrNull { it.release?.id?.ifBlank { null } } ?: return null
        return catalogCall { api.lookupReleaseGroup(release) }.releaseGroup?.id?.ifBlank { null }
    }

    private suspend fun byBarcode(barcodes: List<String>): String? {
        for (code in barcodes.mapNotNull(Barcodes::normalize).filter(Barcodes::hasValidCheckDigit).distinct()) {
            val releases = catalogCall { api.searchReleases(MusicBrainzQueries.anyBarcode(code)) }.releases
            releases.firstOrNull { it.barcode?.trimStart('0') == code.trimStart('0') }?.releaseGroup?.id?.ifBlank { null }?.let { return it }
        }
        return null
    }

    /** Solo con coincidencia fiable de artista y título (RF-11). */
    private suspend fun byArtistAndTitle(detail: ReleaseDetail): String? {
        if (detail.isVarious) return null
        val query = MusicBrainzQueries.releaseGroup(detail.artistDisplay, detail.title)
        return catalogCall { api.searchReleaseGroups(query) }.releaseGroups.firstOrNull { group ->
            SpotifyMatching.isReliable(
                detail.artistDisplay, detail.title,
                MusicBrainzMapper.artistDisplay(group.artistCredit), group.title,
            )
        }?.id?.ifBlank { null }
    }

    private suspend fun albumIn(group: String): SpotifyLink.Album? {
        repeat(MAX_PAGES) { page ->
            val size = MusicBrainzApi.BROWSE_PAGE_SIZE
            val response = catalogCall { api.browseReleases(group, include = "url-rels", offset = page * size) }
            response.releases.asSequence()
                .flatMap { it.relations }
                .firstNotNullOfOrNull { SpotifyLink.albumOrNull(it.url?.resource) }
                ?.let { return it }
            if ((page + 1) * size >= response.releaseCount) return null
        }
        return null
    }

    /** 404 en la búsqueda por URL = MusicBrainz no tiene nada enlazado a esa página. */
    private suspend fun <T> notFoundAsNull(block: suspend () -> T): T? = try {
        catalogCall(block)
    } catch (_: CatalogException.NotFound) {
        null
    }

    private companion object {
        const val DISCOGS = "https://www.discogs.com"

        /** Hasta 300 ediciones: los álbumes con cientos de reediciones no merecen más espera. */
        const val MAX_PAGES = 3
    }
}
