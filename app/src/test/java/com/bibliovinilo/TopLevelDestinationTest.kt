package com.bibliovinilo

import com.bibliovinilo.ui.navigation.LibraryRoute
import com.bibliovinilo.ui.navigation.SearchRoute
import com.bibliovinilo.ui.navigation.SettingsRoute
import com.bibliovinilo.ui.navigation.TopLevelDestination
import com.bibliovinilo.ui.navigation.WishlistRoute
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-00 y T-71: navegación entre Biblioteca, Wishlist, Buscar y Ajustes, en ese orden. */
class TopLevelDestinationTest {
    @Test
    fun `bottom bar shows library, wishlist, search and settings in order`() {
        assertEquals(
            listOf(LibraryRoute, WishlistRoute, SearchRoute(), SettingsRoute),
            TopLevelDestination.entries.map { it.route },
        )
    }
}
