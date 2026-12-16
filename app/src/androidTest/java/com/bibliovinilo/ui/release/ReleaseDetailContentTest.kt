package com.bibliovinilo.ui.release

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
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

    private val pressed = mutableListOf<String>()

    private fun show(status: ListStatus = ListStatus.NONE, saving: Boolean = false, openingSpotify: Boolean = false) = compose.setContent {
        BiblioViniloTheme {
            ReleaseDetailContent(
                detail,
                status,
                onOpenSource = { opened += it },
                saving = saving,
                onAddToLibrary = { pressed += "library" },
                onAddToWishlist = { pressed += "wishlist" },
                onRemove = { pressed += "remove" },
                onView3d = { pressed += "3d" },
                openingSpotify = openingSpotify,
                onOpenSpotify = { pressed += "spotify" },
            )
        }
    }

    // RF-10 · Escenario: Ver un disco guardado en 3D (el botón de la ficha)
    @Test
    fun aSavedRecordOffersTheThreeDViewer() {
        show(status = ListStatus.LIBRARY)
        compose.onNodeWithText("Ver en 3D").performClick()
        assertEquals(listOf("3d"), pressed)
    }

    // RF-10 · Escenario: Edición sin guardar
    @Test
    fun anUnsavedRecordHasNoThreeDViewer() {
        show(status = ListStatus.NONE)
        compose.onNodeWithText("Ver en 3D").assertDoesNotExist()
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
        compose.onNodeWithContentDescription("En tu biblioteca").assertDoesNotExist()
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

    private val allActions = listOf(ACTION_IN_LIBRARY, ACTION_IN_WISHLIST, ACTION_ADD_LIBRARY, ACTION_ADD_WISHLIST, ACTION_REMOVE)

    /** Solo están los iconos [present] de la fila (y siempre Spotify). */
    private fun assertActions(vararg present: String) {
        allActions.forEach { tag ->
            if (tag in present) compose.onNodeWithTag(tag).assertIsDisplayed() else compose.onNodeWithTag(tag).assertDoesNotExist()
        }
        compose.onNodeWithTag(SPOTIFY_BUTTON).assertIsDisplayed()
    }

    // RF-04 · Estado A: en la Biblioteca → biblioteca (indicador) y papelera.
    @Test
    fun aLibraryRecordShowsStateA() {
        show(ListStatus.LIBRARY)
        assertActions(ACTION_IN_LIBRARY, ACTION_REMOVE)
        compose.onNodeWithContentDescription("En tu biblioteca").assertIsDisplayed()
        compose.onNodeWithContentDescription("Borrar de la biblioteca").performClick()
        assertEquals(listOf("remove"), pressed)
    }

    // RF-04 · Estado B: en la Wishlist → wishlist (indicador), añadir a la biblioteca y papelera.
    @Test
    fun aWishlistRecordShowsStateB() {
        show(ListStatus.WISHLIST)
        assertActions(ACTION_IN_WISHLIST, ACTION_ADD_LIBRARY, ACTION_REMOVE)
        compose.onNodeWithContentDescription("En tu wishlist").assertIsDisplayed()
        compose.onNodeWithContentDescription("Añadir a la biblioteca").performClick()
        compose.onNodeWithContentDescription("Borrar de la wishlist").performClick()
        assertEquals(listOf("library", "remove"), pressed)
        assertEquals(emptyList<String>(), opened)
    }

    // RF-04 · Estado C: en ninguna lista → añadir a la biblioteca y a la wishlist.
    @Test
    fun anUnsavedRecordShowsStateC() {
        show()
        assertActions(ACTION_ADD_LIBRARY, ACTION_ADD_WISHLIST)
        compose.onNodeWithContentDescription("Añadir a la biblioteca").performClick()
        compose.onNodeWithContentDescription("Añadir a la wishlist").performClick()
        assertEquals(listOf("library", "wishlist"), pressed)
    }

    // RF-08 · Escenario: Borrar un disco desde su ficha → la fila pasa al estado C sin salir de la ficha.
    @Test
    fun removingFromTheLibraryTurnsTheRowIntoStateC() {
        var status by mutableStateOf(ListStatus.LIBRARY)
        compose.setContent {
            BiblioViniloTheme {
                ReleaseDetailContent(detail, status, onOpenSource = {}, onRemove = { status = ListStatus.NONE })
            }
        }
        assertActions(ACTION_IN_LIBRARY, ACTION_REMOVE)
        compose.onNodeWithTag(ACTION_REMOVE).performClick()
        compose.waitForIdle()
        assertActions(ACTION_ADD_LIBRARY, ACTION_ADD_WISHLIST)
    }

    // RF-11: Spotify siempre, a la derecha de la fila.
    @Test
    fun spotifyIsAlwaysAtTheRightOfTheRow() {
        show(ListStatus.WISHLIST)
        val spotify = compose.onNodeWithTag(SPOTIFY_BUTTON).fetchSemanticsNode().boundsInRoot
        val remove = compose.onNodeWithTag(ACTION_REMOVE).fetchSemanticsNode().boundsInRoot
        assertTrue(spotify.left > remove.right)
        assertEquals(remove.center.y, spotify.center.y, 1f)
        compose.onNodeWithContentDescription("Abrir en Spotify").performClick()
        assertEquals(listOf("spotify"), pressed)
    }

    @Test
    fun whileTheLinkIsSearchedSpotifyWaits() {
        show(openingSpotify = true)
        compose.onNodeWithTag(SPOTIFY_BUTTON).assertIsNotEnabled()
        compose.onNodeWithContentDescription("Buscando en Spotify…").assertIsDisplayed()
    }

    @Test
    fun actionsAreDisabledWhileSaving() {
        show(saving = true)
        compose.onNodeWithTag(ACTION_ADD_LIBRARY).assertIsNotEnabled()
        compose.onNodeWithTag(ACTION_ADD_WISHLIST).assertIsNotEnabled()
    }

    @Test
    fun theSpotifyButtonIsNoLongerAtTheBottom() {
        show()
        compose.onNodeWithText("Abrir en Spotify").assertDoesNotExist()
    }

    // ADR-005: atribución obligatoria junto a los datos de Discogs.
    @Test
    fun discogsDataIsAttributed() {
        show()
        compose.onNodeWithText("Data provided by Discogs").assertIsDisplayed()
    }
}
