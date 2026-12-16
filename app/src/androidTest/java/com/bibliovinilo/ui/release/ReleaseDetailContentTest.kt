package com.bibliovinilo.ui.release

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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

    // RF-11: el botón está siempre, también en discos que no están en ninguna lista.
    @Test
    fun spotifyCanBeOpenedFromAnyRecord() {
        show(status = ListStatus.NONE)
        scrollTo("Abrir en Spotify")
        compose.onNodeWithTag(SPOTIFY_BUTTON).assertIsDisplayed().performClick()
        assertEquals(listOf("spotify"), pressed)
    }

    @Test
    fun whileTheLinkIsSearchedTheButtonSaysSoAndWaits() {
        show(openingSpotify = true)
        scrollTo("Buscando en Spotify")
        compose.onNodeWithTag(SPOTIFY_BUTTON).assertIsNotEnabled()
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

    // RF-05 / RF-06: botones según la lista en la que esté la edición.
    @Test
    fun aNewEditionOffersBothLists() {
        show()
        compose.onNodeWithText("Añadir a mi biblioteca").performClick()
        compose.onNodeWithText("Añadir a la wishlist").performClick()
        assertEquals(listOf("library", "wishlist"), pressed)
    }

    @Test
    fun aWishlistEditionOnlyOffersTheLibrary() {
        show(ListStatus.WISHLIST)
        compose.onNodeWithText("Añadir a la wishlist").assertDoesNotExist()
        compose.onNodeWithText("Añadir a mi biblioteca").performClick()
        assertEquals(listOf("library"), pressed)
    }

    // RF-05 · Escenario: La edición ya está en la Biblioteca → no se ofrece "Añadir a mi biblioteca" (R-01).
    @Test
    fun aLibraryEditionIsNotOfferedAgain() {
        show(ListStatus.LIBRARY)
        compose.onNodeWithText("Añadir a mi biblioteca").assertDoesNotExist()
        compose.onNodeWithText("Añadir a la wishlist").assertIsDisplayed()
    }

    // RF-08 · Escenario: Borrar un disco desde su ficha (el botón, a la vista)
    @Test
    fun aLibraryRecordCanBeRemovedFromItsSheet() {
        show(ListStatus.LIBRARY)
        compose.onNodeWithText("Borrar de la wishlist").assertDoesNotExist()
        compose.onNodeWithText("Borrar de la biblioteca").performClick()
        assertEquals(listOf("remove"), pressed)
    }

    @Test
    fun aWishlistRecordCanBeRemovedFromItsSheet() {
        show(ListStatus.WISHLIST)
        compose.onNodeWithText("Borrar de la biblioteca").assertDoesNotExist()
        compose.onNodeWithText("Borrar de la wishlist").performClick()
        assertEquals(listOf("remove"), pressed)
    }

    @Test
    fun anUnsavedRecordHasNothingToRemove() {
        show()
        compose.onNodeWithText("Borrar de la biblioteca").assertDoesNotExist()
        compose.onNodeWithText("Borrar de la wishlist").assertDoesNotExist()
    }

    @Test
    fun buttonsAreDisabledWhileSaving() {
        show(saving = true)
        compose.onNodeWithText("Añadir a mi biblioteca").assertIsNotEnabled()
        compose.onNodeWithText("Añadir a la wishlist").assertIsNotEnabled()
    }

    // ADR-005: atribución obligatoria junto a los datos de Discogs.
    @Test
    fun discogsDataIsAttributed() {
        show()
        compose.onNodeWithText("Data provided by Discogs").assertIsDisplayed()
    }
}
