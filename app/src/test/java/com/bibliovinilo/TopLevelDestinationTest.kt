package com.bibliovinilo

import com.bibliovinilo.ui.navigation.LibraryRoute
import com.bibliovinilo.ui.navigation.SearchRoute
import com.bibliovinilo.ui.navigation.TopLevelDestination
import com.bibliovinilo.ui.navigation.WishlistRoute
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-00: navegación entre Biblioteca, Wishlist y Buscar, en ese orden. */
class TopLevelDestinationTest {
    @Test
    fun `bottom bar shows library, wishlist and search in order`() {
        assertEquals(
            listOf(LibraryRoute, WishlistRoute, SearchRoute()),
            TopLevelDestination.entries.map { it.route },
        )
    }
}
