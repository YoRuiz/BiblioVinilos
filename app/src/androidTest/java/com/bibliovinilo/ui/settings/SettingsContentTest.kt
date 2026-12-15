package com.bibliovinilo.ui.settings

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.TokenStatus
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-71 / RF-13: la pantalla de Ajustes. */
@RunWith(AndroidJUnit4::class)
class SettingsContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val sorts = mutableListOf<CollectionSort>()
    private val views = mutableListOf<CollectionView>()
    private var tokenChanges = 0

    private fun show(token: TokenStatus = TokenStatus.VALID) = compose.setContent {
        BiblioViniloTheme {
            SettingsContent(
                state = SettingsState(CollectionSort.ARTIST, CollectionView.SHELF, token),
                onSortChange = { sorts += it },
                onViewChange = { views += it },
                onChangeToken = { tokenChanges++ },
                version = "1.2.3",
            )
        }
    }

    // RF-13 · Escenarios: Orden por defecto y Vista por defecto (elegirlos en Ajustes)
    @Test
    fun theDefaultsShowTheCurrentChoiceAndCanBeChanged() {
        show()
        compose.onNodeWithText("Artista").assertIsSelected()
        compose.onNodeWithText("Título").assertIsNotSelected()
        compose.onNodeWithText("Estantería").assertIsSelected()

        compose.onNodeWithText("Título").performClick()
        compose.onNodeWithText("Lista").performClick()

        assertEquals(listOf(CollectionSort.TITLE), sorts)
        assertEquals(listOf(CollectionView.LIST), views)
    }

    // RF-13 · Escenario: Cambiar el token (sin mostrarlo)
    @Test
    fun theTokenIsDescribedButNeverShownAndCanBeChanged() {
        show()
        compose.onNodeWithText("Tienes un token guardado", substring = true).assertExists()
        compose.onNodeWithText("Cambiar token").performClick()
        assertEquals(1, tokenChanges)
    }

    @Test
    fun aRejectedTokenIsExplained() {
        show(TokenStatus.REJECTED)
        compose.onNodeWithText("Discogs ha rechazado tu token", substring = true).assertExists()
    }

    // RF-13 · Escenario: Acerca de
    @Test
    fun aboutShowsTheVersionSourcesAndAttributions() {
        show()
        val list = compose.onNodeWithTag(SETTINGS_LIST)
        for (text in listOf("Versión 1.2.3", "Data provided by Discogs", "not affiliated with", "MusicBrainz bajo licencia CC0", "SIL Open Font License")) {
            list.performScrollToNode(hasText(text, substring = true))
            compose.onNodeWithText(text, substring = true).assertExists()
        }
    }
}
