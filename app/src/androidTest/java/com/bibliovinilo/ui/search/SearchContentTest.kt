package com.bibliovinilo.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-32 / RF-03: búsqueda por texto y n.º de catálogo, resultados paginados y paso a la obra. */
@RunWith(AndroidJUnit4::class)
class SearchContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun candidate(id: String, details: String) = EditionCandidate(
        externalId = id, workId = "10362", artist = "Pink Floyd", title = "The Dark Side Of The Moon",
        details = details, highlights = emptyList(), vinylHex = null, thumbUrl = null,
    )

    private val loaded = PagedState.Loaded(
        items = listOf(candidate("1873013", "UK · 1973 · Harvest · SHVL 804"), candidate("367104", "US · 1973 · Harvest · SMAS-11163")),
        totalItems = 1017,
        next = PageToken(CatalogSourceId.DISCOGS, 2),
    )

    private fun show(results: PagedState) = compose.setContent {
        var query by remember { mutableStateOf("") }
        var catno by remember { mutableStateOf("") }
        BiblioViniloTheme {
            SearchContent(
                query = query,
                catno = catno,
                results = results,
                onQueryChange = { query = it; calls += "q:$it" },
                onCatnoChange = { catno = it; calls += "c:$it" },
                onSubmit = { calls += "submit" },
                onScan = { calls += "scan" },
                onSelect = { calls += "select:${it.externalId}" },
                onOpenWork = { calls += "work:${it.workId}" },
                onLoadMore = { calls += "more" },
                onRetry = { calls += "retry" },
            )
        }
    }

    @Test
    fun searchNeedsTextOrCatalogNumber() {
        show(PagedState.Idle)
        compose.onNodeWithText("Buscar").assertIsNotEnabled()
        compose.onNodeWithText("N.º de catálogo (opcional)").performTextInput("SHVL 804")
        compose.onNodeWithText("Buscar").assertIsEnabled().performClick()
        assertEquals(listOf("c:SHVL 804", "submit"), calls)
    }

    @Test
    fun resultsShowTheTotalAndLeadToEditionsAndWorks() {
        show(loaded)
        compose.onNodeWithText("1.017 resultados en vinilo").assertIsDisplayed()
        compose.onNodeWithText("UK · 1973 · Harvest · SHVL 804").performClick()
        compose.onAllNodesWithText("Otras ediciones de esta obra").onFirst().performClick()
        assertEquals(listOf("select:1873013", "work:10362"), calls)
    }

    @Test
    fun moreResultsCanBeLoaded() {
        show(loaded)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Cargar más"))
        compose.onNodeWithText("Cargar más").performClick()
        assertEquals(listOf("more"), calls)
    }

    @Test
    fun noMatchesSuggestsFewerWords() {
        show(PagedState.Empty)
        compose.onNodeWithText("No hay vinilos que coincidan", substring = true).assertIsDisplayed()
    }

    @Test
    fun workEditionsListShowsItsTotal() {
        compose.setContent {
            BiblioViniloTheme {
                WorkEditionsContent(
                    title = "The Dark Side Of The Moon",
                    artist = "Pink Floyd",
                    editions = loaded.copy(totalItems = 675),
                    onSelect = { calls += "select:${it.externalId}" },
                    onLoadMore = {},
                    onRetry = {},
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText("675 ediciones en vinilo").assertIsDisplayed()
        compose.onNodeWithText("Otras ediciones de esta obra").assertDoesNotExist()
        compose.onNodeWithText("US · 1973 · Harvest · SMAS-11163").performClick()
        assertEquals(listOf("select:367104"), calls)
    }
}
