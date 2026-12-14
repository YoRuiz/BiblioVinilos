package com.bibliovinilo.ui.collection

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.SortKeys
import com.bibliovinilo.domain.sort.sectionsFor
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-50 / RF-07: lista compacta con contador, filtro, orden y cabeceras. */
@RunWith(AndroidJUnit4::class)
class CollectionContentTest {

    @get:Rule
    val compose = createComposeRule()

    private fun item(id: String, artist: String, title: String, year: Int?, various: Boolean = false) = CollectionItem(
        releaseId = id, externalId = "ext-$id", artist = artist, isVarious = various, title = title, year = year,
        coverPath = null, thumbUrl = null, artistSortKey = SortKeys.artistSortKey(artist, various),
        titleSortKey = SortKeys.titleSortKey(title), searchText = SortKeys.normalize("$artist $title ${year ?: ""}"),
    )

    private val items = listOf(
        item("1", "Pink Floyd", "The Dark Side Of The Moon", 1973),
        item("2", "The Beatles", "Abbey Road", 1969),
        item("3", "Björk", "Debut", null),
        item("4", "Various", "Now 1", 2004, various = true),
    )

    private val events = mutableListOf<String>()

    private fun show(
        sort: CollectionSort = CollectionSort.ARTIST,
        state: CollectionState = CollectionState.Loaded(items.sectionsFor(sort), total = items.size, shown = items.size),
        query: String = "",
        kind: CollectionKind = CollectionKind.LIBRARY,
        canMove: Boolean = false,
    ) = compose.setContent {
        BiblioViniloTheme {
            CollectionContent(
                kind = kind,
                state = state,
                sort = sort,
                query = query,
                onSortChange = { events += "sort:$it" },
                onQueryChange = { events += "query:$it" },
                onOpen = { events += "open:${it.externalId}" },
                onMoveToLibrary = if (canMove) ({ events += "move:${it.externalId}" }) else null,
            )
        }
    }

    @Test
    fun countSectionsAndRowsAreShown() {
        show()
        compose.onNodeWithText("4 discos").assertIsDisplayed()
        compose.onNodeWithText("B").assertIsDisplayed()
        compose.onNodeWithText("Abbey Road").assertIsDisplayed()
        compose.onNodeWithText("Varios artistas").assertIsDisplayed()
        compose.onNodeWithText("Artista").assertIsSelected()
    }

    @Test
    fun byYearTheHeadersAreDecadesWithNoYearLast() {
        show(sort = CollectionSort.YEAR_ASC)
        compose.onNodeWithText("Años 60").assertIsDisplayed()
        compose.onNodeWithText("Años 70").assertIsDisplayed()
        compose.onNodeWithText("Años 2000").assertIsDisplayed()
        compose.onNodeWithTag(COLLECTION_LIST).performScrollToNode(hasText("Sin año"))
        compose.onNodeWithText("Año ↑").assertIsSelected()
    }

    @Test
    fun pressingYearAgainReversesTheOrder() {
        show(sort = CollectionSort.YEAR_ASC)
        compose.onNodeWithText("Año ↑").performClick()
        compose.onNodeWithText("Título").performClick()
        assertEquals(listOf("sort:YEAR_DESC", "sort:TITLE"), events)
    }

    @Test
    fun typingFiltersAndARowOpensTheRecordSheet() {
        show()
        compose.onNodeWithText("Buscar en tu colección").performTextInput("floyd")
        compose.onNodeWithText("The Dark Side Of The Moon").performClick()
        assertEquals(listOf("query:floyd", "open:ext-1"), events)
    }

    @Test
    fun aFilterWithoutMatchesSaysSoAndKeepsTheTotal() {
        show(state = CollectionState.Loaded(emptyList(), total = 4, shown = 0), query = "metallica")
        compose.onNodeWithText("0 de 4").assertIsDisplayed()
        compose.onNodeWithText("Ningún disco coincide con «metallica»").assertIsDisplayed()
        compose.onNodeWithContentDescription("Borrar el filtro").assertExists()
    }

    // RF-09 · «Lo tengo» en cada disco de la Wishlist.
    @Test
    fun gotItButtonMovesTheRecord() {
        show(kind = CollectionKind.WISHLIST, canMove = true)
        compose.onNodeWithText("Pink Floyd · 1973").assertIsDisplayed()
        compose.onAllNodesWithText("Lo tengo").onFirst().performClick()
        assertEquals(listOf("move:ext-2"), events)
    }

    // RF-09 · «… (o deslizo)».
    @Test
    fun swipingRightMovesTheRecord() {
        show(kind = CollectionKind.WISHLIST, canMove = true)
        compose.onNodeWithText("Abbey Road").performTouchInput { swipeRight() }
        compose.waitUntil(3_000) { events.isNotEmpty() }
        assertEquals(listOf("move:ext-2"), events)
    }

    @Test
    fun theLibraryHasNoGotItButton() {
        show()
        compose.onNodeWithText("Lo tengo").assertDoesNotExist()
        compose.onNodeWithText("1973").assertIsDisplayed()
    }

    @Test
    fun anEmptyWishlistInvitesToAddRecords() {
        show(state = CollectionState.Empty, kind = CollectionKind.WISHLIST)
        compose.onNodeWithText("Wishlist").assertIsDisplayed()
        compose.onNodeWithText("Aquí irán los discos que te gustaría tener").assertIsDisplayed()
        compose.onNodeWithText("Buscar en tu colección").assertDoesNotExist()
    }
}
