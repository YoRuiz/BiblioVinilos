package com.bibliovinilo.ui.collection

import com.bibliovinilo.domain.sort.CollectionView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
        view: CollectionView = CollectionView.LIST,
        canExport: Boolean = false,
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
                onRemove = { events += "remove:${it.externalId}" },
                view = view,
                onViewChange = { events += "view:$it" },
                onExport = if (canExport) ({ events += "export" }) else null,
            )
        }
    }

    // RF-15: «Exportar PDF» solo en la Wishlist con discos (Escenario: Wishlist vacía)
    @Test
    fun theWishlistWithRecordsOffersThePdfExport() {
        show(kind = CollectionKind.WISHLIST, canExport = true)
        compose.onNodeWithText("Exportar PDF").performClick()
        assertEquals(listOf("export"), events)
    }

    @Test
    fun anEmptyWishlistOrTheLibraryDoNotOfferThePdf() {
        var state by mutableStateOf<CollectionState>(CollectionState.Empty)
        var export by mutableStateOf(true)
        compose.setContent {
            BiblioViniloTheme {
                CollectionContent(
                    kind = CollectionKind.WISHLIST, state = state, sort = CollectionSort.ARTIST, query = "",
                    onSortChange = {}, onQueryChange = {}, onOpen = {}, onExport = if (export) ({}) else null,
                )
            }
        }
        compose.onNodeWithText("Exportar PDF").assertDoesNotExist()
        state = CollectionState.Loaded(items.sectionsFor(CollectionSort.ARTIST), total = items.size, shown = items.size)
        compose.onNodeWithText("Exportar PDF").assertExists()
        export = false // la Biblioteca no lo pasa
        compose.onNodeWithText("Exportar PDF").assertDoesNotExist()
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

    // RF-08 · deslizar a la izquierda pide borrar, en las dos listas.
    @Test
    fun swipingLeftAsksToRemove() {
        show(kind = CollectionKind.WISHLIST, canMove = true)
        compose.onNodeWithText("Abbey Road").performTouchInput { swipeLeft() }
        compose.waitUntil(3_000) { events.isNotEmpty() }
        assertEquals(listOf("remove:ext-2"), events)
    }

    // Regresión T-43: al volver un disco («Deshacer») no debe repetirse la acción del deslizamiento.
    @Test
    fun aRecordThatComesBackDoesNotRepeatTheSwipe() {
        var shown by mutableStateOf(items)
        compose.setContent {
            BiblioViniloTheme {
                CollectionContent(
                    kind = CollectionKind.LIBRARY,
                    state = CollectionState.Loaded(shown.sectionsFor(CollectionSort.ARTIST), shown.size, shown.size),
                    sort = CollectionSort.ARTIST,
                    query = "",
                    onSortChange = {},
                    onQueryChange = {},
                    onOpen = {},
                    onRemove = { events += "remove:${it.externalId}" },
                    view = CollectionView.LIST,
                )
            }
        }
        compose.onNodeWithText("Abbey Road").performTouchInput { swipeLeft() }
        compose.waitUntil(3_000) { events.isNotEmpty() }
        compose.runOnIdle { shown = items.filterNot { it.releaseId == "2" } }
        compose.onNodeWithText("Abbey Road").assertDoesNotExist()
        compose.runOnIdle { shown = items }
        compose.onNodeWithText("Abbey Road").assertIsDisplayed()
        compose.waitForIdle()
        assertEquals(listOf("remove:ext-2"), events)
    }

    // RF-08 · alternativa accesible al deslizamiento.
    @Test
    fun rowsOfferARemoveAccessibilityAction() {
        show()
        val node = compose.onAllNodes(hasCustomAction("Borrar")).onFirst().fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.CustomActions].first { it.label == "Borrar" }.action() }
        assertEquals(listOf("remove:ext-2"), events)
    }

    @Test
    fun theRemoveDialogNamesTheRecordAndTheList() {
        var result = ""
        compose.setContent {
            BiblioViniloTheme {
                RemoveDialog(CollectionKind.LIBRARY, items[1], onConfirm = { result = "ok" }, onDismiss = { result = "no" })
            }
        }
        compose.onNodeWithText("¿Borrar de tu biblioteca?").assertIsDisplayed()
        compose.onNodeWithText("«Abbey Road» de The Beatles dejará de estar en tu biblioteca. La wishlist no cambia.").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals("no", result)
    }

    // T-52 · Estantería: una parada por disco con «título, artista, año»; pulsar abre la ficha.
    @Test
    fun theShelfShowsEachRecordAndOpensIt() {
        show(view = CollectionView.SHELF)
        compose.onNodeWithContentDescription("Abbey Road, The Beatles, 1969").assertIsDisplayed()
        compose.onNodeWithContentDescription("Now 1, Varios artistas, 2004").assertExists()
        compose.onNodeWithContentDescription("Debut, Björk").assertExists()
        compose.onNodeWithContentDescription("Abbey Road, The Beatles, 1969").performClick()
        assertEquals(listOf("open:ext-2"), events)
    }

    // T-52 · en la estantería no se desliza: pulsación larga con «Lo tengo» y «Borrar».
    @Test
    fun longPressOnTheShelfOffersGotItAndRemove() {
        show(kind = CollectionKind.WISHLIST, canMove = true, view = CollectionView.SHELF)
        compose.onNodeWithContentDescription("Abbey Road, The Beatles, 1969").performTouchInput { longClick() }
        compose.onNodeWithText("Lo tengo").performClick()
        compose.onNodeWithContentDescription("Abbey Road, The Beatles, 1969").performTouchInput { longClick() }
        compose.onNodeWithText("Borrar").performClick()
        assertEquals(listOf("move:ext-2", "remove:ext-2"), events)
    }

    @Test
    fun theShelfOffersTheSameAccessibilityActions() {
        show(kind = CollectionKind.WISHLIST, canMove = true, view = CollectionView.SHELF)
        val node = compose.onNodeWithContentDescription("Abbey Road, The Beatles, 1969").fetchSemanticsNode()
        val labels = node.config[SemanticsActions.CustomActions].map { it.label }
        assertEquals(listOf("Lo tengo", "Borrar"), labels)
        compose.runOnIdle { node.config[SemanticsActions.CustomActions].last().action() }
        assertEquals(listOf("remove:ext-2"), events)
    }

    @Test
    fun theToggleSwitchesBetweenShelfAndList() {
        show(view = CollectionView.SHELF)
        compose.onNodeWithContentDescription("Ver como lista").performClick()
        assertEquals(listOf("view:LIST"), events)
    }

    @Test
    fun anEmptyWishlistInvitesToAddRecords() {
        show(state = CollectionState.Empty, kind = CollectionKind.WISHLIST)
        compose.onNodeWithText("Wishlist").assertIsDisplayed()
        compose.onNodeWithText("Aquí irán los discos que te gustaría tener").assertIsDisplayed()
        compose.onNodeWithText("Buscar en tu colección").assertDoesNotExist()
    }
}

private fun hasCustomAction(label: String) = androidx.compose.ui.test.SemanticsMatcher("acción $label") { node ->
    node.config.getOrElse(SemanticsActions.CustomActions) { emptyList() }.any { it.label == label }
}
