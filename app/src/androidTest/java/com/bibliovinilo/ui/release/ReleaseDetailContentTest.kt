package com.bibliovinilo.ui.release

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliovinilo.data.catalog.discogs.DiscogsMapper
import com.bibliovinilo.data.catalog.discogs.DiscogsRelease
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-40 / RF-04: la ficha completa muestra toda la información de una edición real. */
@RunWith(AndroidJUnit4::class)
class ReleaseDetailContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val detail: ReleaseDetail by lazy {
        val raw = InstrumentationRegistry.getInstrumentation().context.assets
            .open("release_9287809.json").bufferedReader().use { it.readText() }
        DiscogsMapper.toDetail(CatalogModule.provideJson().decodeFromString(DiscogsRelease.serializer(), raw), raw)
            .copy(originalYear = 1973)
    }

    private val opened = mutableListOf<String>()

    private fun show(status: ListStatus = ListStatus.NONE) = compose.setContent {
        BiblioViniloTheme { ReleaseDetailContent(detail, status, onOpenSource = { opened += it }) }
    }

    private fun scrollTo(text: String) =
        compose.onNodeWithTag(RELEASE_DETAIL_LIST).performScrollToNode(hasText(text, substring = true))

    @Test
    fun recordSectionShowsTitleYearsAndParticularities() {
        show()
        compose.onNodeWithText("The Dark Side Of The Moon").assertIsDisplayed()
        compose.onNodeWithText("Edición de 2016 · Original de 1973").assertIsDisplayed()
        scrollTo("180 g")
        compose.onNodeWithText("180 g").assertIsDisplayed()
        compose.onNodeWithText("En tu biblioteca").assertDoesNotExist()
    }

    @Test
    fun editionSectionShowsCountryLabelsFormatAndBarcode() {
        show()
        scrollTo("Europa")
        compose.onNodeWithText("Europa").assertIsDisplayed()
        compose.onNodeWithText("Pink Floyd Records · PFRLP8", substring = true).assertIsDisplayed()
        scrollTo("4 de noviembre de 2016")
        compose.onNodeWithText("LP").assertIsDisplayed()
        scrollTo("5099902987613")
    }

    @Test
    fun tracksAreListedBySideWithDurations() {
        show()
        scrollTo("Cara A")
        scrollTo("Speak To Me")
        compose.onNodeWithText("1:25").assertIsDisplayed()
        scrollTo("Cara B")
        scrollTo("Eclipse")
    }

    @Test
    fun genresCreditsNotesAndMatricesAreShown() {
        show()
        scrollTo("Rock")
        scrollTo("Créditos")
        scrollTo("Notas de la edición")
        scrollTo("Matrices e identificadores")
        scrollTo("PFRLP8-A")
    }

    @Test
    fun longListsAreCollapsedUntilAsked() {
        // Ficha recortada para que la sección quepa en pantalla y el botón se vea.
        val matrices = detail.identifiers.filter { it.type == "Matrix / Runout" }.take(5)
        val society = detail.identifiers.filter { it.type == "Rights Society" }
        compose.setContent {
            BiblioViniloTheme {
                ReleaseDetailContent(
                    detail.copy(identifiers = matrices + society, tracklist = emptyList(), credits = emptyList(), notes = null),
                    ListStatus.NONE,
                    onOpenSource = {},
                )
            }
        }
        scrollTo("Mostrar los 6")
        compose.onNodeWithText("Sociedad de derechos", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Mostrar los 6").performClick()
        compose.onNodeWithText("Sociedad de derechos", substring = true).assertExists()
        compose.onNodeWithText("Mostrar menos").assertExists()
    }

    @Test
    fun theSourceCanBeOpened() {
        show()
        scrollTo("Ver en Discogs")
        compose.onNodeWithText("Ver en Discogs").performClick()
        assertTrue(opened.single().contains("discogs.com/release/9287809"))
    }

    @Test
    fun theLibraryIndicatorIsShown() {
        show(ListStatus.LIBRARY)
        compose.onNodeWithText("En tu biblioteca").assertIsDisplayed()
    }

    @Test
    fun theWishlistIndicatorIsShown() {
        show(ListStatus.WISHLIST)
        compose.onNodeWithText("En tu wishlist").assertIsDisplayed()
        assertEquals(emptyList<String>(), opened)
    }
}
