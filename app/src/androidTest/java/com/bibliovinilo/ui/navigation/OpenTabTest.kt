package com.bibliovinilo.ui.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** La barra inferior: la Biblioteca y la Wishlist vuelven a la lista; Buscar sigue donde estaba. */
class OpenTabTest {

    @get:Rule
    val rule = createComposeRule()

    private lateinit var nav: NavHostController

    @Before
    fun setUp() {
        rule.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = LibraryRoute) {
                composable<LibraryRoute> { Text("lista biblioteca") }
                composable<WishlistRoute> { Text("lista wishlist") }
                composable<SearchRoute> { Text("buscar") }
                composable<SettingsRoute> { Text("ajustes") }
                composable<TokenRoute> { Text("cambiar token") }
                composable<BarcodeResultsRoute> { Text("resultados") }
                composable<ReleaseDetailRoute> { Text("ficha ${it.toRoute<ReleaseDetailRoute>().externalId}") }
            }
        }
    }

    private fun go(action: NavHostController.() -> Unit) {
        rule.runOnIdle { nav.action() }
        rule.waitForIdle()
    }

    @Test
    fun goingBackToTheLibraryShowsTheListNotTheOpenRecord() {
        go { navigate(ReleaseDetailRoute("1")) }
        go { openTab(TopLevelDestination.WISHLIST) }
        go { openTab(TopLevelDestination.LIBRARY) }
        rule.onNodeWithText("lista biblioteca").assertExists()
        rule.onNodeWithText("ficha 1").assertDoesNotExist()
    }

    @Test
    fun goingBackToTheWishlistShowsTheListNotTheOpenRecord() {
        go { openTab(TopLevelDestination.WISHLIST) }
        go { navigate(ReleaseDetailRoute("2")) }
        go { openTab(TopLevelDestination.LIBRARY) }
        go { openTab(TopLevelDestination.WISHLIST) }
        rule.onNodeWithText("lista wishlist").assertExists()
        rule.onNodeWithText("ficha 2").assertDoesNotExist()
    }

    @Test
    fun tappingTheCurrentTabFromARecordGoesBackToTheList() {
        go { navigate(ReleaseDetailRoute("1")) }
        go { openTab(TopLevelDestination.LIBRARY) }
        rule.onNodeWithText("lista biblioteca").assertExists()
        rule.onNodeWithText("ficha 1").assertDoesNotExist()
    }

    @Test
    fun searchKeepsItsResultsWhenComingBack() {
        go { openTab(TopLevelDestination.SEARCH) }
        go { navigate(BarcodeResultsRoute("123")) }
        go { openTab(TopLevelDestination.LIBRARY) }
        go { openTab(TopLevelDestination.SEARCH) }
        rule.onNodeWithText("resultados").assertExists()
    }

    // RF-13: tras cambiar el token se vuelve a Ajustes; la pestaña siempre abre Ajustes.
    @Test
    fun settingsIsATabThatOpensAtItsRoot() {
        go { openTab(TopLevelDestination.SETTINGS) }
        go { navigate(TokenRoute) }
        go { popBackStack() }
        rule.onNodeWithText("ajustes").assertExists()
        go { navigate(TokenRoute) }
        go { openTab(TopLevelDestination.LIBRARY) }
        go { openTab(TopLevelDestination.SETTINGS) }
        rule.onNodeWithText("ajustes").assertExists()
        rule.onNodeWithText("cambiar token").assertDoesNotExist()
    }
}
