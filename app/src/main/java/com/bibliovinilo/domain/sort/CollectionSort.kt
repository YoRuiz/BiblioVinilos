package com.bibliovinilo.domain.sort

/** Datos mínimos de una edición para ordenarla y agruparla (RF-07). */
interface Sortable {
    /** Resultado de [SortKeys.artistSortKey]. */
    val artistSortKey: String

    /** Resultado de [SortKeys.titleSortKey]. */
    val titleSortKey: String

    /** Año de la edición; `null` si no se conoce ("Sin año"). */
    val year: Int?
}

/** Los tres únicos criterios de ordenación (RF-07, P-05). */
enum class CollectionSort {
    /** A-Z por artista; desempate año ↑ y título. */
    ARTIST,

    /** Año de edición ascendente; desempate artista y título. */
    YEAR_ASC,

    /** Año de edición descendente; desempate artista y título. */
    YEAR_DESC,

    /** A-Z por título; desempate artista. */
    TITLE,
}

object CollectionComparators {

    /** Sin año siempre al final (RF-07), también en orden descendente. */
    private val yearAscNullsLast = compareBy<Sortable, Int?>(nullsLast()) { it.year }
    private val yearDescNullsLast = compareBy<Sortable, Int?>(nullsLast(reverseOrder())) { it.year }

    private val byArtist = compareBy<Sortable> { it.artistSortKey }
    private val byTitle = compareBy<Sortable> { it.titleSortKey }

    fun of(sort: CollectionSort): Comparator<Sortable> = when (sort) {
        CollectionSort.ARTIST -> byArtist.then(yearAscNullsLast).then(byTitle)
        CollectionSort.YEAR_ASC -> yearAscNullsLast.then(byArtist).then(byTitle)
        CollectionSort.YEAR_DESC -> yearDescNullsLast.then(byArtist).then(byTitle)
        CollectionSort.TITLE -> byTitle.then(byArtist)
    }
}

fun <T : Sortable> List<T>.sortedFor(sort: CollectionSort): List<T> =
    sortedWith(CollectionComparators.of(sort))
