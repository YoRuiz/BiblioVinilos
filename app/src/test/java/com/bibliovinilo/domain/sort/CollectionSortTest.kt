package com.bibliovinilo.domain.sort

import com.bibliovinilo.domain.sort.SortKeys.artistSortKey
import com.bibliovinilo.domain.sort.SortKeys.titleSortKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-12 / RF-07: comparadores y agrupaciones. */
class CollectionSortTest {

    private data class Disc(
        val artist: String,
        val title: String,
        override val year: Int?,
        val various: Boolean = false,
    ) : Sortable {
        override val artistSortKey = artistSortKey(artist, various)
        override val titleSortKey = titleSortKey(title)
        override fun toString() = title
    }

    private val abbeyRoad = Disc("The Beatles", "Abbey Road", 1969)
    private val revolver = Disc("The Beatles", "Revolver", 1966)
    private val help = Disc("The Beatles", "Help!", 1965)
    private val bjork = Disc("Björk", "Debut", 1993)
    private val camaron = Disc("Camarón", "La Leyenda Del Tiempo", 1979)
    private val nirvana = Disc("Nirvana (2)", "Nevermind", 1991)
    private val various = Disc("Various", "Nuggets", 1972, various = true)
    private val noYear = Disc("Aphex Twin", "Untitled", null)
    private val bjorkUndated = Disc("Björk", "Bootleg", null)

    private val all = listOf(abbeyRoad, nirvana, noYear, camaron, various, help, bjork, revolver, bjorkUndated)

    @Test
    fun `by artist ignores articles and breaks ties by year then title`() {
        assertEquals(
            listOf(noYear, help, revolver, abbeyRoad, bjork, bjorkUndated, camaron, nirvana, various),
            all.sortedFor(CollectionSort.ARTIST),
        )
    }

    @Test
    fun `by year ascending breaks ties by artist and leaves no year at the end`() {
        val sameYear = Disc("ABBA", "Arrival", 1966)
        val sorted = (all + sameYear).sortedFor(CollectionSort.YEAR_ASC)
        assertEquals(
            listOf(help, sameYear, revolver, abbeyRoad, various, camaron, nirvana, bjork, noYear, bjorkUndated),
            sorted,
        )
    }

    @Test
    fun `by year descending still leaves no year at the end`() {
        assertEquals(
            listOf(bjork, nirvana, camaron, various, abbeyRoad, revolver, help, noYear, bjorkUndated),
            all.sortedFor(CollectionSort.YEAR_DESC),
        )
    }

    @Test
    fun `alphabetical by title ignores articles and breaks ties by artist`() {
        val otherDebut = Disc("Arctic Monkeys", "Debut", 2006)
        assertEquals(
            listOf(abbeyRoad, bjorkUndated, otherDebut, bjork, help, camaron, nirvana, various, revolver, noYear),
            (all + otherDebut).sortedFor(CollectionSort.TITLE),
        )
    }

    @Test
    fun `artist sections use the initial ignoring articles and put various under V`() {
        val sections = all.sectionsFor(CollectionSort.ARTIST)
        assertEquals(
            listOf('A', 'B', 'C', 'N', 'V').map { SectionKey.Letter(it) },
            sections.map { it.key },
        )
        assertEquals(listOf(noYear), sections[0].items)
        assertEquals(listOf(help, revolver, abbeyRoad, bjork, bjorkUndated), sections[1].items)
        assertEquals(listOf(various), sections.last().items)
    }

    @Test
    fun `year sections group by year with Sin anio last`() {
        val sections = all.sectionsFor(CollectionSort.YEAR_ASC, YearGrouping.YEAR)
        assertEquals(SectionKey.Year(1965), sections.first().key)
        assertEquals(SectionKey.NoYear, sections.last().key)
        assertEquals(listOf(noYear, bjorkUndated), sections.last().items)
    }

    // P-13: por defecto, por década.
    @Test
    fun `year sections group by decade by default`() {
        val keys = all.sectionsFor(CollectionSort.YEAR_ASC).map { it.key }
        assertEquals(SectionKey.Decade(1960), keys.first())
        assertEquals(SectionKey.NoYear, keys.last())
    }

    @Test
    fun `year sections can group by decade`() {
        val keys = all.sectionsFor(CollectionSort.YEAR_DESC, YearGrouping.DECADE).map { it.key }
        assertEquals(
            listOf(SectionKey.Decade(1990), SectionKey.Decade(1970), SectionKey.Decade(1960), SectionKey.NoYear),
            keys,
        )
    }

    @Test
    fun `titles starting with a number go to the symbol section first`() {
        val numeric = Disc("Adele", "21", 2011)
        val sections = listOf(abbeyRoad, numeric).sectionsFor(CollectionSort.TITLE)
        assertEquals(listOf(SectionKey.NumberOrSymbol, SectionKey.Letter('A')), sections.map { it.key })
    }

    @Test
    fun `empty collection has no sections`() {
        assertEquals(emptyList<Section<Disc>>(), emptyList<Disc>().sectionsFor(CollectionSort.ARTIST))
    }

    @Test
    fun `every item lands in exactly one section`() {
        CollectionSort.entries.forEach { sort ->
            YearGrouping.entries.forEach { grouping ->
                val sections = all.sectionsFor(sort, grouping)
                assertEquals("$sort/$grouping", all.sortedFor(sort), sections.flatMap { it.items })
                assertEquals("$sort/$grouping cabeceras repetidas", sections.size, sections.map { it.key }.toSet().size)
            }
        }
    }
}
