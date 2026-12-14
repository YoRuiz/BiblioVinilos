package com.bibliovinilo.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector
import com.bibliovinilo.R
import kotlinx.serialization.Serializable

@Serializable
data object LibraryRoute

@Serializable
data object WishlistRoute

@Serializable
data object SearchRoute

/** Escáner a pantalla completa, sin barra inferior (RF-01). */
@Serializable
data object ScannerRoute

/** Pestañas de nivel superior, en el orden en que aparecen en la barra inferior. */
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    LIBRARY(LibraryRoute, R.string.nav_library, Icons.Rounded.LibraryMusic),
    WISHLIST(WishlistRoute, R.string.nav_wishlist, Icons.Rounded.Favorite),
    SEARCH(SearchRoute, R.string.nav_search, Icons.Rounded.Search),
}
