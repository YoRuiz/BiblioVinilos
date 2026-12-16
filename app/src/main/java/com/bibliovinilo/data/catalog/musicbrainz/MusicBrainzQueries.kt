package com.bibliovinilo.data.catalog.musicbrainz

import com.bibliovinilo.domain.sort.SortKeys

/**
 * Consultas Lucene para la búsqueda de MusicBrainz.
 *
 * Filtro de vinilo (RF-03): `format:vinyl` solo coincide con el formato "Vinyl" a secas
 * (3 resultados frente a 37 en la prueba real), así que se enumeran los formatos de vinilo.
 */
internal object MusicBrainzQueries {

    private const val VINYL_FILTER =
        "(format:\"Vinyl\" OR format:\"12\\\" Vinyl\" OR format:\"10\\\" Vinyl\" OR format:\"7\\\" Vinyl\")"

    private val SPECIAL = Regex("""([+\-!(){}\[\]^"~*?:\\/]|&&|\|\|)""")

    fun barcode(code: String) = "barcode:$code AND $VINYL_FILTER"

    /** Cualquier formato: para llegar al álbum de la edición y su enlace de Spotify (RF-11). */
    fun anyBarcode(code: String) = "barcode:$code"

    /** Álbum por título y artista exactos (frase); la coincidencia fiable se comprueba después (RF-11). */
    fun releaseGroup(artist: String, title: String) =
        "releasegroup:\"${escapePhrase(title)}\" AND artist:\"${escapePhrase(SortKeys.stripDisambiguation(artist))}\""

    /** Cada palabra debe aparecer en el título o en el artista. */
    fun text(query: String?, catno: String?): String {
        val parts = mutableListOf<String>()
        query?.trim()?.split(Regex("""\s+"""))?.filter { it.isNotBlank() }?.forEach { word ->
            val term = escape(word)
            if (term.isNotBlank()) parts += "(release:$term OR artist:$term)"
        }
        catno?.trim()?.takeIf { it.isNotBlank() }?.let { parts += "catno:\"${escapePhrase(it)}\"" }
        return (parts + VINYL_FILTER).joinToString(" AND ")
    }

    internal fun escape(term: String): String = term.replace(SPECIAL) { "\\${it.value}" }

    private fun escapePhrase(text: String): String = text.replace("\\", "\\\\").replace("\"", "\\\"")
}
