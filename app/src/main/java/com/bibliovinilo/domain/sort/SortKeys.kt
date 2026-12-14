package com.bibliovinilo.domain.sort

import java.text.Normalizer

/**
 * Claves de ordenación de la colección (RF-07, plan técnico §4).
 * Se calculan al guardar la edición (`artist_sort`, `title_sort`) y se comparan como texto plano.
 */
object SortKeys {

    /** Clave con la que se ordenan los recopilatorios "Varios artistas" (RF-07). */
    const val VARIOUS = "varios"

    /**
     * Artículos iniciales que se mueven al final ("The Beatles" → "beatles, the").
     * Lista abierta según la especificación: inglés, español, francés, alemán e italiano.
     */
    private val ARTICLES = listOf(
        "the", "a", "an",
        "el", "la", "los", "las", "lo",
        "les", "le",
        "die", "der", "das",
        "il", "gli",
    )

    /** "Nirvana (2)" → "Nirvana": sufijo de desambiguación de Discogs. */
    private val DISCOGS_SUFFIX = Regex("""\s*\(\d+\)$""")
    private val COMBINING_MARKS = Regex("""\p{Mn}+""")
    private val SPACES = Regex("""\s+""")

    fun artistSortKey(artist: String, isVarious: Boolean = false): String {
        if (isVarious) return VARIOUS
        return articleLast(normalize(artist.replace(DISCOGS_SUFFIX, "")))
    }

    /** Nombre para mostrar sin el sufijo de desambiguación de Discogs: "Nirvana (2)" → "Nirvana". */
    fun stripDisambiguation(artist: String): String = artist.replace(DISCOGS_SUFFIX, "").trim()

    fun titleSortKey(title: String): String = articleLast(normalize(title))

    /** Minúsculas, sin acentos ni diacríticos y con espacios simples. */
    internal fun normalize(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase()
            .replace(SPACES, " ")

    private fun articleLast(text: String): String {
        // "l'" va pegado a la palabra: "l'imperatrice" → "imperatrice, l'".
        if (text.startsWith("l'") && text.length > 2) return "${text.substring(2)}, l'"
        val firstSpace = text.indexOf(' ')
        if (firstSpace <= 0) return text
        val first = text.substring(0, firstSpace)
        return if (first in ARTICLES) "${text.substring(firstSpace + 1)}, $first" else text
    }
}
