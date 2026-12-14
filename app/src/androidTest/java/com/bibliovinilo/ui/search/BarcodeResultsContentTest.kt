package com.bibliovinilo.ui.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-31 / RF-02: escenario «Código compartido por varias ediciones» y estados sin resultados. */
@RunWith(AndroidJUnit4::class)
class BarcodeResultsContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun candidate(id: String, details: String, highlights: List<String>, hex: String? = null) = EditionCandidate(
        externalId = id,
        workId = "10362",
        artist = "Pink Floyd",
        title = "The Dark Side Of The Moon",
        details = details,
        highlights = highlights,
        vinylHex = hex,
        thumbUrl = null,
    )

    private fun show(state: BarcodeSearchState) = compose.setContent {
        BiblioViniloTheme {
            BarcodeResultsContent(
                barcode = "5099902987613",
                state = state,
                onSelect = { calls += "select:$it" },
                onRetry = { calls += "retry" },
                onManualSearch = { calls += "manual" },
                onScanAgain = { calls += "scan" },
                onBack = { calls += "back" },
            )
        }
    }

    @Test
    fun threeEditionsAreDifferentiatedAndChoosingOneOpensIt() {
        show(
            BarcodeSearchState.Multiple(
                listOf(
                    candidate("9287809", "UK · 2016 · Pink Floyd Records · PFRLP8", listOf("180 g", "Reedición")),
                    candidate("30443351", "Europe · 2023 · Pink Floyd Records · PFRLP50", listOf("Vinilo transparente", "180 g"), "#E6ECEF"),
                    candidate("9296607", "US · 2016 · Pink Floyd Records · PFRLP8", listOf("Remasterizada")),
                ),
            ),
        )
        compose.onNodeWithText("3 ediciones con este código").assertIsDisplayed()
        compose.onNodeWithText("UK · 2016 · Pink Floyd Records · PFRLP8").assertIsDisplayed()
        compose.onNodeWithText("Europe · 2023 · Pink Floyd Records · PFRLP50").assertIsDisplayed()
        compose.onNodeWithText("US · 2016 · Pink Floyd Records · PFRLP8").assertIsDisplayed()
        compose.onNodeWithText("Vinilo transparente").assertIsDisplayed()

        compose.onNodeWithText("Europe · 2023 · Pink Floyd Records · PFRLP50").performClick()
        assertEquals(listOf("select:30443351"), calls)
    }

    @Test
    fun noResultsOffersManualSearchAndScanningAgain() {
        show(BarcodeSearchState.Empty)
        compose.onNodeWithText("No encontramos ninguna edición", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Buscar a mano").performClick()
        compose.onNodeWithText("Escanear otro").performClick()
        assertEquals(listOf("manual", "scan"), calls)
    }

    @Test
    fun offlineExplainsAndRetries() {
        show(BarcodeSearchState.Failed(SearchFailure.OFFLINE))
        compose.onNodeWithText("Sin conexión", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Reintentar").performClick()
        compose.onNodeWithText("Buscar a mano").performClick()
        assertEquals(listOf("retry", "manual"), calls)
    }

    @Test
    fun loadingShowsProgress() {
        show(BarcodeSearchState.Loading)
        compose.onNodeWithText("Buscando ediciones…").assertIsDisplayed()
    }
}
