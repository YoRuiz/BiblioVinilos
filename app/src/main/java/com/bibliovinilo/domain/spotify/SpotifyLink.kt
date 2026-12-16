package com.bibliovinilo.domain.spotify

import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.sort.SortKeys
import java.net.URLEncoder

/** Adónde lleva «Abrir en Spotify» (RF-11). */
sealed interface SpotifyLink {
    val url: String

    /** El álbum en Spotify, encontrado en MusicBrainz. */
    data class Album(override val url: String) : SpotifyLink

    /** Búsqueda en Spotify con artista y título, cuando no se conoce el álbum. */
    data class Search(override val url: String) : SpotifyLink

    companion object {
        private const val ALBUM_PREFIX = "https://open.spotify.com/album/"
        private const val SEARCH_PREFIX = "https://open.spotify.com/search/"

        /** Solo enlaces de álbum de Spotify; cualquier otra URL se descarta. */
        fun albumOrNull(url: String?): Album? = url?.trim()
            ?.replaceFirst("http://", "https://")
            ?.takeIf { it.startsWith(ALBUM_PREFIX) && it.length > ALBUM_PREFIX.length }
            ?.let(::Album)

        /** «artista título» (sin «Varios artistas» ni el sufijo «(2)» de Discogs), codificado para la ruta. */
        fun searchFor(detail: ReleaseDetail): Search {
            val artist = if (detail.isVarious) "" else SortKeys.stripDisambiguation(detail.artistDisplay)
            val query = "$artist ${detail.title}".trim().replace(Regex("""\s+"""), " ")
            return Search(SEARCH_PREFIX + URLEncoder.encode(query, "UTF-8").replace("+", "%20"))
        }
    }
}

/**
 * Puerto: busca el enlace del álbum en Spotify de una edición (RF-11, ADR-009).
 * Devuelve `null` si no lo hay; lanza [com.bibliovinilo.domain.catalog.CatalogException] si no se pudo consultar.
 */
fun interface SpotifyAlbumFinder {
    suspend fun findAlbum(detail: ReleaseDetail): SpotifyLink.Album?
}

/** Resuelve el enlace de la ficha, con caché para las ediciones guardadas (RF-11). */
fun interface SpotifyLinkResolver {
    suspend fun resolve(detail: ReleaseDetail): SpotifyLink
}

/**
 * Coincidencia fiable de RF-11: artista y título normalizados iguales, sin acentos, mayúsculas,
 * puntuación ni sufijos de edición ("(Remastered)", "Deluxe Edition"…).
 */
object SpotifyMatching {

    private val EDITION_WORDS =
        "remaster|remastered|deluxe|edition|expanded|anniversary|version|reissue|bonus|special|collector"
    private val BRACKETED = Regex("""[(\[][^)\]]*\b($EDITION_WORDS)\b[^)\]]*[)\]]""")
    private val DASH_SUFFIX = Regex("""\s+-\s+[^-]*\b($EDITION_WORDS)\b.*$""")
    private val TRAILING_EDITION = Regex("""\s+(deluxe|expanded|remastered|remaster|anniversary)(\s+(edition|version))?$""")
    private val PUNCTUATION = Regex("""[^\p{L}\p{N}]+""")

    fun isReliable(artist: String, title: String, otherArtist: String, otherTitle: String): Boolean =
        key(SortKeys.stripDisambiguation(artist)) == key(SortKeys.stripDisambiguation(otherArtist)) &&
            key(title) == key(otherTitle)

    internal fun key(text: String): String {
        var t = SortKeys.normalize(text).replace("&", " and ")
        t = t.replace(BRACKETED, " ").replace(DASH_SUFFIX, "")
        t = t.replace(PUNCTUATION, " ").trim()
        t = t.replace(TRAILING_EDITION, "")
        return t.replace(PUNCTUATION, " ").trim()
    }
}
