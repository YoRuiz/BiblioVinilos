package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.ReleaseDao
import com.bibliovinilo.data.db.ReleaseEntity
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.spotify.SpotifyAlbumFinder
import com.bibliovinilo.domain.spotify.SpotifyLink
import com.bibliovinilo.domain.spotify.SpotifyLinkResolver
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enlace de «Abrir en Spotify» (RF-11). Si la edición está en una lista, el resultado se guarda
 * con ella; si no se encontró, se vuelve a buscar pasados [RETRY_AFTER]. Sin conexión o si
 * MusicBrainz falla, búsqueda en Spotify y nada guardado, para intentarlo la próxima vez.
 */
@Singleton
class CachedSpotifyLinkResolver @Inject constructor(
    private val finder: SpotifyAlbumFinder,
    private val releaseDao: ReleaseDao,
    private val clock: Clock,
) : SpotifyLinkResolver {

    override suspend fun resolve(detail: ReleaseDetail): SpotifyLink {
        val saved = releaseDao.findByExternalId(CatalogSource.valueOf(detail.source.name), detail.externalId)
        cached(saved)?.let { return it.album ?: SpotifyLink.searchFor(detail) }
        val album = try {
            finder.findAlbum(detail)
        } catch (_: CatalogException) {
            return SpotifyLink.searchFor(detail)
        }
        saved?.let { releaseDao.setSpotify(it.id, album?.url, clock.millis()) }
        return album ?: SpotifyLink.searchFor(detail)
    }

    /** Resultado guardado aún válido: un álbum siempre; «no encontrado» durante [RETRY_AFTER]. */
    private fun cached(saved: ReleaseEntity?): Cached? {
        val checkedAt = saved?.spotifyCheckedAt ?: return null
        SpotifyLink.albumOrNull(saved.spotifyAlbumUrl)?.let { return Cached(it) }
        return Cached(null).takeIf { clock.millis() - checkedAt < RETRY_AFTER.toMillis() }
    }

    private class Cached(val album: SpotifyLink.Album?)

    companion object {
        val RETRY_AFTER: Duration = Duration.ofDays(30)
    }
}
