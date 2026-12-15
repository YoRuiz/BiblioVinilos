package com.bibliovinilo.ui.welcome

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.data.auth.TokenCheck
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-33 / RF-14: bienvenida con tutorial y aviso de token rechazado. */
@RunWith(AndroidJUnit4::class)
class TokenContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()

    private fun show(firstUse: Boolean = true, state: TokenFormState = TokenFormState()) = compose.setContent {
        BiblioViniloTheme {
            TokenContent(
                firstUse = firstUse,
                state = state,
                onTokenChange = { events += "token:$it" },
                onSubmit = { events += "submit" },
                onBack = { events += "back" },
            )
        }
    }

    @Test
    fun theWelcomeExplainsHowToGetTheToken() {
        show()
        compose.onNodeWithText("Antes de empezar").assertIsDisplayed()
        compose.onNodeWithText("Paso 2: Ve a Ajustes → Desarrolladores (Settings → Developers).").assertExists()
        compose.onNodeWithText("Paso 3: Pulsa «Generate new token» y copia el token.").assertExists()
        compose.onNodeWithText("Abrir Discogs → Desarrolladores").assertExists()
        compose.onNodeWithText("El token se guarda cifrado solo en este móvil y solo se envía a Discogs.").assertExists()
    }

    @Test
    fun typingAndStartingSendTheToken() {
        show()
        compose.onNodeWithTag(TOKEN_FIELD).performScrollTo().performTextInput("abc123")
        compose.onNodeWithText("Empezar").performScrollTo().performClick()
        assertEquals(listOf("token:abc123", "submit"), events)
    }

    @Test
    fun theTokenIsHiddenUntilAsked() {
        show(state = TokenFormState(token = "secreto123"))
        // Campo de contraseña: se dibuja con puntos y TalkBack no lo lee en voz alta.
        compose.onNodeWithTag(TOKEN_FIELD).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        compose.onNodeWithContentDescription("Mostrar el token").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Ocultar el token").assertExists()
    }

    // RF-14 · Escenarios: Token incorrecto y Sin conexión
    @Test
    fun errorsSayWhatHappened() {
        show(state = TokenFormState(token = "x", error = TokenCheck.INVALID))
        compose.onNodeWithText("Discogs no reconoce este token. Cópialo de nuevo desde Ajustes → Desarrolladores.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun offlineErrorAsksForAConnection() {
        show(state = TokenFormState(token = "x", error = TokenCheck.NO_CONNECTION))
        compose.onNodeWithText("Hace falta conexión para comprobar el token. Inténtalo de nuevo cuando tengas internet.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun whileCheckingTheButtonIsReplacedByProgress() {
        show(state = TokenFormState(token = "x", checking = true))
        compose.onNodeWithText("Comprobando con Discogs…").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Empezar").assertDoesNotExist()
    }

    @Test
    fun changingTheTokenHasItsOwnTitleAndBack() {
        show(firstUse = false)
        compose.onNodeWithText("Tu token de Discogs").assertIsDisplayed()
        compose.onNodeWithText("Guardar").performScrollTo().assertExists()
        compose.onNodeWithContentDescription("Volver").performClick()
        assertEquals(listOf("back"), events)
    }

    // RF-14 · Escenario: Discogs rechaza el token guardado
    @Test
    fun theRejectedBannerOffersToChangeTheToken() {
        compose.setContent { BiblioViniloTheme { TokenRejectedBanner(onFix = { events += "fix" }) } }
        compose.onNodeWithText("Discogs ya no acepta tu token. Tu colección sigue aquí, pero para buscar discos hace falta uno nuevo.")
            .assertIsDisplayed()
        compose.onNodeWithText("Cambiar token").performClick()
        assertEquals(listOf("fix"), events)
    }
}
