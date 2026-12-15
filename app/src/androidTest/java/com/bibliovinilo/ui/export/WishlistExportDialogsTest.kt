package com.bibliovinilo.ui.export

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.export.PdfLayout
import com.bibliovinilo.ui.collection.ExportStep
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-72 / RF-15: los diálogos de «Exportar PDF». */
@RunWith(AndroidJUnit4::class)
class WishlistExportDialogsTest {

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()
    private var step by mutableStateOf<ExportStep>(ExportStep.Choosing)
    private var layout by mutableStateOf(PdfLayout.LIST)

    private fun show() = compose.setContent {
        BiblioViniloTheme {
            WishlistExportDialogs(
                step = step,
                layout = layout,
                onLayoutChange = { layout = it; events += "layout:$it" },
                onSave = { events += "save" },
                onShare = { events += "share" },
                onAcceptNotice = { events += "accept" },
                onCancel = { events += "cancel" },
                onShareLaunched = { events += "launched" },
            )
        }
    }

    // RF-15 · Escenarios: Exportar alterna y Guardar en el móvil
    @Test
    fun theLayoutIsChosenAndThenSavedOrShared() {
        show()
        compose.onNodeWithText("Exportar la wishlist a PDF").assertExists()
        compose.onNodeWithText("Lista").assertIsSelected()
        compose.onNodeWithText("Alterna").performClick()
        compose.onNodeWithText("Alterna").assertIsSelected()
        compose.onNodeWithText("Guardar").performClick()
        compose.onNodeWithText("Compartir").performClick()
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals(listOf("layout:ALTERNATE", "save", "share", "cancel"), events)
    }

    // RF-15 · Escenario: Compartir (aviso de las carátulas)
    @Test
    fun theShareNoticeExplainsCoversArePersonal() {
        step = ExportStep.ShareNotice
        show()
        compose.onNodeWithText("Carátulas de uso personal").assertExists()
        compose.onNodeWithText("no lo compartas con otras personas", substring = true).assertExists()
        compose.onNodeWithText("Entendido, compartir").performClick()
        assertEquals(listOf("accept"), events)
    }

    @Test
    fun whileWorkingItSaysSo() {
        step = ExportStep.Working
        show()
        compose.onNodeWithText("Creando el PDF…").assertExists()
    }
}
