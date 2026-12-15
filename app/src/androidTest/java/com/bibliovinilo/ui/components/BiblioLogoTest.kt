package com.bibliovinilo.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-05: el logo se anuncia una sola vez como "BiblioVinilos" (RNF-06). */
@RunWith(AndroidJUnit4::class)
class BiblioLogoTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun logoIsAnnouncedWithAppName() {
        rule.setContent { BiblioViniloTheme { BiblioLogo() } }
        rule.onNodeWithContentDescription("BiblioVinilos").assertIsDisplayed()
    }
}
