package com.bibliovinilo.ui.collection

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.CollectionEntry
import com.bibliovinilo.data.db.CollectionItemEntity
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.data.db.ReleaseEntity
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.domain.sort.Section
import com.bibliovinilo.domain.sort.SectionKey
import com.bibliovinilo.domain.sort.SortKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-50 / RF-07: orden, cabeceras (por década, P-13), filtro y contador de la colección. */
class CollectionStateTest {

    private val json = CatalogModule.provideJson()

    private fun entry(
        id: String,
        artist: String,
        title: String,
        year: Int?,
        cover: String? = "/covers/$id.img",
        images: String? = null,
        various: Boolean = false,
    ) = CollectionEntry(
        CollectionItemEntity(id = "i-$id", releaseId = id, list = CollectionList.LIBRARY, addedAt = 0),
        ReleaseEntity(
            id = id, source = CatalogSource.DISCOGS, externalId = "ext-$id", title = title, artistDisplay = artist,
            artistSort = SortKeys.artistSortKey(artist, various), isVarious = various, year = year,
            titleSort = SortKeys.titleSortKey(title), coverLocalPath = cover, imagesJson = images, fetchedAt = 0,
        ),
    )

    private val items = listOf(
        entry("1", "Pink Floyd", "The Dark Side Of The Moon", 1973),
        entry("2", "The Beatles", "Abbey Road", 1969),
        entry("3", "Camarón de la Isla", "La Leyenda del Tiempo", 1979),
        entry("4", "Björk", "Debut", null),
        entry("5", "Nirvana (2)", "Nevermind", 1991),
        entry("6", "Various", "Now That's What I Call Music", 2004, various = true),
    ).map { it.toItem(json) }

    private suspend fun state(sort: CollectionSort, query: String = "", all: List<CollectionItem> = items) =
        collectionState(flowOf(all), flowOf(sort), flowOf(query)).first()

    @Test
    fun `an empty list is empty, not zero results`() = runTest {
        assertEquals(CollectionState.Empty, state(CollectionSort.ARTIST, all = emptyList()))
    }

    @Test
    fun `by artist the sections are initials ignoring articles`() = runTest {
        val loaded = state(CollectionSort.ARTIST) as CollectionState.Loaded
        assertEquals(
            listOf("B", "C", "N", "P", "V").map { SectionKey.Letter(it[0]) },
            loaded.sections.map { it.key },
        )
        // The Beatles va en la B y Björk también (sin diacríticos).
        assertEquals(listOf("Abbey Road", "Debut"), loaded.sections.first().items.map { it.title }.sorted())
        assertEquals(6, loaded.total)
        assertEquals(6, loaded.shown)
    }

    // P-13: al ordenar por año, cabeceras por década y «Sin año» al final.
    @Test
    fun `by year the sections are decades with no year last`() = runTest {
        val asc = state(CollectionSort.YEAR_ASC) as CollectionState.Loaded
        assertEquals(
            listOf(SectionKey.Decade(1960), SectionKey.Decade(1970), SectionKey.Decade(1990), SectionKey.Decade(2000), SectionKey.NoYear),
            asc.sections.map { it.key },
        )
        assertEquals(listOf("The Dark Side Of The Moon", "La Leyenda del Tiempo"), asc.sections[1].items.map { it.title })
        val desc = state(CollectionSort.YEAR_DESC) as CollectionState.Loaded
        assertEquals(SectionKey.Decade(2000), desc.sections.first().key)
        assertEquals(SectionKey.NoYear, desc.sections.last().key)
    }

    @Test
    fun `by title the sections are initials of the title ignoring articles`() = runTest {
        val loaded = state(CollectionSort.TITLE) as CollectionState.Loaded
        // "The Dark Side…" → D; "La Leyenda…" → L.
        assertEquals(listOf('A', 'D', 'L', 'N'), loaded.sections.map { (it.key as SectionKey.Letter).letter })
    }

    @Test
    fun `the filter ignores case and accents and keeps the total`() = runTest {
        val loaded = state(CollectionSort.ARTIST, query = "  CAMARON  isla ") as CollectionState.Loaded
        assertEquals(listOf("La Leyenda del Tiempo"), loaded.sections.flatMap { it.items }.map { it.title })
        assertEquals(1, loaded.shown)
        assertEquals(6, loaded.total)

        val byYear = state(CollectionSort.ARTIST, query = "1973") as CollectionState.Loaded
        assertEquals(1, byYear.shown)

        val none = state(CollectionSort.ARTIST, query = "metallica") as CollectionState.Loaded
        assertEquals(0, none.shown)
        assertTrue(none.sections.isEmpty())
    }

    @Test
    fun `changing the sort or the list updates the state`() = runTest {
        val sort = MutableStateFlow(CollectionSort.ARTIST)
        val all = MutableStateFlow(items.take(2))
        val flow = collectionState(all, sort, flowOf(""))
        assertEquals(2, (flow.first() as CollectionState.Loaded).total)
        sort.value = CollectionSort.YEAR_ASC
        all.value = items
        val loaded = flow.first() as CollectionState.Loaded
        assertEquals(6, loaded.total)
        assertEquals(SectionKey.Decade(1960), loaded.sections.first().key)
    }

    // T-52: cada sección se reparte en baldas; la última puede ir incompleta.
    @Test
    fun `sections are split into shelves of the given width`() = runTest {
        val loaded = state(CollectionSort.YEAR_ASC) as CollectionState.Loaded
        val seventies = loaded.sections[1]
        assertEquals(listOf(2), seventies.shelves(3).map { it.items.size })
        assertEquals(listOf(1, 1), seventies.shelves(1).map { it.items.size })
        val all = Section(SectionKey.Letter('X'), items)
        assertEquals(listOf(3, 3), all.shelves(3).map { it.items.size })
        assertEquals(listOf(4, 2), all.shelves(4).map { it.items.size })
        assertEquals("Claves únicas para la lista", 2, all.shelves(4).map { it.key }.toSet().size)
    }

    // T-51 / RNF-02: ordenar, agrupar y filtrar 500 discos es inmediato (margen sobre 100–200).
    @Test
    fun `five hundred records are sorted grouped and filtered quickly`() = runTest {
        val many = (1..500).map { n -> entry("$n", "Artista ${n % 50}", "Disco $n", 1960 + n % 64).toItem(json) }
        val start = System.nanoTime()
        CollectionSort.entries.forEach { sort -> state(sort, all = many) }
        val filtered = state(CollectionSort.ARTIST, query = "artista 7", all = many) as CollectionState.Loaded
        val millis = (System.nanoTime() - start) / 1_000_000
        assertEquals(500, filtered.total)
        assertTrue("Tardó $millis ms", millis < 1_000)
    }

    @Test
    fun `items carry the stored vinyl colour or black`() {
        val red = entry("9", "Artista", "Rojo", 2020).let {
            it.copy(release = it.release.copy(vinylColor = "red", vinylColorHex = "#C62828"))
        }.toItem(json)
        assertEquals(VinylColor("red", "#C62828", VinylFinish.SOLID), red.vinyl)
        assertEquals(VinylColor.BLACK, items.first().vinyl)
    }

    @Test
    fun `items show the local cover or else the catalog thumbnail`() {
        val local = entry("1", "Pink Floyd", "Animals", 1977).toItem(json)
        assertEquals("/covers/1.img", local.coverPath)
        assertNull(local.thumbUrl)

        val images = """[{"type":"secondary","url":"https://img/b.jpg"},{"type":"primary","url":"https://img/a.jpg","thumbUrl":"https://img/a-150.jpg"}]"""
        val remote = entry("2", "Pink Floyd", "Animals", 1977, cover = null, images = images).toItem(json)
        assertNull(remote.coverPath)
        assertEquals("https://img/a-150.jpg", remote.thumbUrl)

        assertEquals("Nirvana", items.first { it.title == "Nevermind" }.artist)
        assertTrue(items.first { it.title.startsWith("Now") }.isVarious)
    }
}
