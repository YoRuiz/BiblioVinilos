package com.bibliovinilo.domain.sort

/**
 * Cabecera de sección de la colección (RF-07). La UI la convierte en texto
 * ("A", "1973", "Años 70", "Sin año"); el dominio no conoce cadenas de la interfaz.
 */
sealed interface SectionKey {
    /** Inicial en mayúscula (A-Z). */
    data class Letter(val letter: Char) : SectionKey

    /** Empieza por número o símbolo. */
    data object NumberOrSymbol : SectionKey

    data class Year(val year: Int) : SectionKey

    /** Primer año de la década: 1970 → "Años 70". */
    data class Decade(val startYear: Int) : SectionKey

    data object NoYear : SectionKey
}

/** Cómo se agrupan las secciones al ordenar por año; por década según P-13. */
enum class YearGrouping { YEAR, DECADE }

data class Section<T>(val key: SectionKey, val items: List<T>)

/**
 * Ordena y agrupa en secciones consecutivas. Como los elementos ya van ordenados,
 * cada cabecera aparece una sola vez y "Sin año" queda al final.
 */
fun <T : Sortable> List<T>.sectionsFor(
    sort: CollectionSort,
    yearGrouping: YearGrouping = YearGrouping.DECADE,
): List<Section<T>> {
    val sections = mutableListOf<Section<T>>()
    var currentKey: SectionKey? = null
    var current = mutableListOf<T>()
    for (item in sortedFor(sort)) {
        val key = sectionKeyOf(item, sort, yearGrouping)
        if (key != currentKey) {
            currentKey?.let { sections += Section(it, current) }
            currentKey = key
            current = mutableListOf()
        }
        current += item
    }
    currentKey?.let { sections += Section(it, current) }
    return sections
}

fun sectionKeyOf(item: Sortable, sort: CollectionSort, yearGrouping: YearGrouping): SectionKey =
    when (sort) {
        CollectionSort.ARTIST -> initialOf(item.artistSortKey)
        CollectionSort.TITLE -> initialOf(item.titleSortKey)
        CollectionSort.YEAR_ASC, CollectionSort.YEAR_DESC -> {
            val year = item.year
            when {
                year == null -> SectionKey.NoYear
                yearGrouping == YearGrouping.DECADE -> SectionKey.Decade(year - Math.floorMod(year, 10))
                else -> SectionKey.Year(year)
            }
        }
    }

private fun initialOf(sortKey: String): SectionKey {
    val first = sortKey.firstOrNull() ?: return SectionKey.NumberOrSymbol
    return if (first in 'a'..'z') SectionKey.Letter(first.uppercaseChar()) else SectionKey.NumberOrSymbol
}
