package com.bibliovinilo.ui.release

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.performClick
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.RemovedRelease
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-41: el aviso tras añadir se ve aunque el ViewModel lo dé por visto en el acto. */
@RunWith(AndroidJUnit4::class)
class DetailMessageEffectTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theMessageIsShownOnceAndCleared() {
        var shown = 0
        compose.setContent {
            var message by remember { mutableStateOf<DetailMessage?>(DetailMessage.MOVED_TO_LIBRARY) }
            val snackbar = remember { SnackbarHostState() }
            BiblioViniloTheme {
                DetailMessageEffect(message, snackbar, onShown = { shown++; message = null })
                SnackbarHost(snackbar)
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Movido de la wishlist a tu biblioteca").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Movido de la wishlist a tu biblioteca").assertExists()
        assertEquals(1, shown)
    }

    // RF-08 · Escenario: Deshacer desde la ficha
    @Test
    fun aRemovalNamesTheRecordAndOffersUndo() {
        val removed = RemovedRelease("r1", ListStatus.WISHLIST)
        val results = mutableListOf<Pair<RemovedRelease, Boolean>>()
        compose.setContent {
            var message by remember { mutableStateOf<DetailMessage?>(DetailMessage.REMOVED) }
            val snackbar = remember { SnackbarHostState() }
            BiblioViniloTheme {
                DetailMessageEffect(
                    message,
                    snackbar,
                    onShown = { message = null },
                    removed = removed,
                    title = "Kind of Blue",
                    onRemovalResult = { r, undo -> results += r to undo },
                )
                SnackbarHost(snackbar)
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("«Kind of Blue» borrado de tu wishlist").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Deshacer").performClick()
        compose.waitUntil(5_000) { results.isNotEmpty() }
        assertEquals(listOf(removed to true), results)
    }

}
