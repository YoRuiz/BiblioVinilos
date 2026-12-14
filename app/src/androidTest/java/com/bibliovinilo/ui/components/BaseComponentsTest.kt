package com.bibliovinilo.ui.components

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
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

/** T-02: componentes base accesibles (RNF-06). */
@RunWith(AndroidJUnit4::class)
class BaseComponentsTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun emptyStateShowsFriendlyMessageAndAction() {
        rule.setContent {
            BiblioViniloTheme {
                EmptyState(
                    message = "Tu estantería está esperando su primer disco",
                    action = { PillButton(text = "Buscar un disco", onClick = {}) },
                )
            }
        }
        rule.onNodeWithText("Tu estantería está esperando su primer disco").assertIsDisplayed()
        rule.onNodeWithText("Buscar un disco").assertIsDisplayed()
    }

    @Test
    fun pillButtonInvokesOnClick() {
        var clicks = 0
        rule.setContent {
            BiblioViniloTheme {
                PillButton(text = "Añadir a mi biblioteca", onClick = { clicks++ }, style = PillButtonStyle.Tonal)
            }
        }
        rule.onNodeWithText("Añadir a mi biblioteca").assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun sectionHeaderIsAnnouncedAsHeading() {
        rule.setContent { BiblioViniloTheme { SectionHeader("Sin año") } }
        rule.onNodeWithText("Sin año")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }
}
