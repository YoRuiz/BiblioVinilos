package com.bibliovinilo.ui.collection

import com.bibliovinilo.domain.sort.CollectionView
import android.util.Log
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.SortKeys
import com.bibliovinilo.domain.sort.sectionsFor
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T-51 / RNF-02, prueba sencilla: la colección prevista es de 100–200 discos y se prueba con
 * 500 de margen. Se recorre la lista entera en las dos vistas; si algo se atasca o falla al
 * componer, el test no llega al último disco. El tiempo queda en el log como referencia
 * (en el emulador y en depuración no es representativo de un móvil real).
 */
@RunWith(AndroidJUnit4::class)
class CollectionPerformanceTest {

    @get:Rule
    val compose = createComposeRule()

    private val finishes = listOf(
        VinylColor.BLACK,
        VinylColor("red", "#C62828", VinylFinish.SOLID),
        VinylColor("clear", "#B3E5FC", VinylFinish.TRANSLUCENT),
        VinylColor("marbled", "#8D6E63", VinylFinish.MARBLED),
        VinylColor("splatter", "#F6C945", VinylFinish.SPLATTER),
    )

    private val items = (1..COUNT).map { n ->
        val artist = "Artista ${('A'..'Z').elementAt(n % 26)}${n % 37}"
        val title = "Disco $n"
        val year = if (n % 41 == 0) null else 1960 + n % 64
        CollectionItem(
            releaseId = "r$n", externalId = "e$n", artist = artist, isVarious = false, title = title, year = year,
            coverPath = null, thumbUrl = null, artistSortKey = SortKeys.artistSortKey(artist, false),
            titleSortKey = SortKeys.titleSortKey(title), searchText = SortKeys.normalize("$artist $title"),
            vinyl = finishes[n % finishes.size],
        )
    }

    private fun scrollToTheEnd(view: CollectionView) {
        val sort = CollectionSort.TITLE
        val sections = items.sectionsFor(sort)
        val last = sections.last().items.last()
        compose.setContent {
            BiblioViniloTheme {
                CollectionContent(
                    kind = CollectionKind.LIBRARY,
                    state = CollectionState.Loaded(sections, COUNT, COUNT),
                    sort = sort,
                    query = "",
                    onSortChange = {},
                    onQueryChange = {},
                    onOpen = {},
                    view = view,
                )
            }
        }
        val target = if (view == CollectionView.SHELF) {
            hasContentDescription(last.title, substring = true)
        } else {
            hasText(last.title)
        }
        val start = System.nanoTime()
        var swipes = 0
        while (compose.onAllNodes(target).fetchSemanticsNodes().isEmpty() && swipes < MAX_SWIPES) {
            compose.onNodeWithTag(COLLECTION_LIST).performTouchInput { swipeUp(durationMillis = SWIPE_MILLIS) }
            compose.waitForIdle()
            swipes++
        }
        val millis = (System.nanoTime() - start) / 1_000_000
        Log.i(TAG, "$view: $COUNT discos recorridos en $swipes deslizamientos, $millis ms")
        assertTrue("No se llegó al último disco en $view", compose.onAllNodes(target).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun the500RecordShelfScrollsToTheEnd() = scrollToTheEnd(CollectionView.SHELF)

    @Test
    fun the500RecordListScrollsToTheEnd() = scrollToTheEnd(CollectionView.LIST)

    private companion object {
        const val COUNT = 500
        const val MAX_SWIPES = 400
        const val SWIPE_MILLIS = 150L
        const val TAG = "T51"
    }
}
