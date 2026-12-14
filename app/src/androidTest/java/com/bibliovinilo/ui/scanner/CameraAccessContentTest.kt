package com.bibliovinilo.ui.scanner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-30 / RF-01: explicación del permiso y escenario «Permiso denegado». */
@RunWith(AndroidJUnit4::class)
class CameraAccessContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(access: CameraAccess, canAskAgain: Boolean = false) = compose.setContent {
        BiblioViniloTheme {
            CameraAccessContent(
                access = access,
                canAskAgain = canAskAgain,
                onAllow = { calls += "allow" },
                onOpenSettings = { calls += "settings" },
                onManualSearch = { calls += "manual" },
                onClose = { calls += "close" },
            )
        }
    }

    @Test
    fun firstTimeExplainsWhyTheCameraIsNeeded() {
        show(CameraAccess.Rationale)
        compose.onNodeWithText("Escanear tus discos").assertIsDisplayed()
        compose.onNodeWithText("solo para leer el código de barras", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Permitir cámara").performClick()
        assertEquals(listOf("allow"), calls)
    }

    @Test
    fun deniedShowsMessageSettingsAndManualSearch() {
        show(CameraAccess.Denied)
        compose.onNodeWithText("Sin permiso de cámara").assertIsDisplayed()
        compose.onNodeWithText("activa el permiso de cámara", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Abrir Ajustes").performClick()
        compose.onNodeWithText("Buscar a mano").performClick()
        compose.onNodeWithText("Volver a pedir permiso").assertDoesNotExist()
        assertEquals(listOf("settings", "manual"), calls)
    }

    @Test
    fun deniedOnceStillOffersToAskAgain() {
        show(CameraAccess.Denied, canAskAgain = true)
        compose.onNodeWithText("Volver a pedir permiso").performClick()
        assertEquals(listOf("allow"), calls)
    }

    @Test
    fun withoutCameraOnlyManualSearchIsOffered() {
        show(CameraAccess.NoCamera)
        compose.onNodeWithText("Este dispositivo no tiene cámara").assertIsDisplayed()
        compose.onNodeWithText("Permitir cámara").assertDoesNotExist()
        compose.onNodeWithText("Buscar a mano").performClick()
        compose.onNodeWithContentDescription("Cerrar escáner").performClick()
        assertEquals(listOf("manual", "close"), calls)
    }

    @Test
    fun torchButtonOnlyAppearsWhenAvailable() {
        compose.setContent {
            BiblioViniloTheme {
                ScannerOverlay(torchAvailable = false, torchOn = false, onToggleTorch = { calls += "torch" }, onClose = {})
            }
        }
        compose.onNodeWithContentDescription("Encender linterna").assertDoesNotExist()
        compose.onNodeWithText("Apunta al código de barras del disco").assertIsDisplayed()
    }

    @Test
    fun torchButtonToggles() {
        compose.setContent {
            BiblioViniloTheme {
                ScannerOverlay(torchAvailable = true, torchOn = false, onToggleTorch = { calls += "torch" }, onClose = {})
            }
        }
        compose.onNodeWithContentDescription("Encender linterna").performClick()
        assertEquals(listOf("torch"), calls)
    }
}
