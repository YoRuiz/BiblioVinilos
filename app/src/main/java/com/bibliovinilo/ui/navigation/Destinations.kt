package com.bibliovinilo.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.bibliovinilo.R
import kotlinx.serialization.Serializable

@Serializable
data object LibraryRoute

@Serializable
data object WishlistRoute

/** Ajustes: orden y vista por defecto, token y Acerca de (RF-13). */
@Serializable
data object SettingsRoute

/** Pestaña Buscar; [query] llega prellenada cuando el código no dio resultados (RF-02). */
@Serializable
data class SearchRoute(val query: String? = null)

/** Ediciones que comparten un código de barras (RF-02). */
@Serializable
data class BarcodeResultsRoute(val barcode: String)

/** Ediciones en vinilo de una obra; título y artista llegan desde el resultado (RF-03). */
@Serializable
data class WorkEditionsRoute(val workId: String, val title: String, val artist: String)

/** Ficha de una edición del catálogo (RF-04). */
@Serializable
data class ReleaseDetailRoute(val externalId: String)

/** Bienvenida del primer uso: pide el token de Discogs (RF-14). Sin barra inferior. */
@Serializable
data object WelcomeRoute

/** Cambiar el token, cuando Discogs lo rechaza o desde Ajustes (RF-13, RF-14). Sin barra inferior. */
@Serializable
data object TokenRoute

/** Visor 3D de un disco guardado, a pantalla completa (RF-10). [source] es un [CatalogSourceId]. */
@Serializable
data class VinylViewerRoute(val source: String, val externalId: String)

/** Escáner a pantalla completa, sin barra inferior (RF-01). */
@Serializable
data object ScannerRoute

/**
 * Pestañas de nivel superior, en el orden en que aparecen en la barra inferior.
 * [opensAtRoot]: al pulsarla se vuelve a su pantalla principal aunque se dejara una ficha abierta;
 * si no, se recupera donde se quedó (Buscar conserva los resultados).
 */
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val opensAtRoot: Boolean,
) {
    LIBRARY(LibraryRoute, R.string.nav_library, Icons.Rounded.LibraryMusic, opensAtRoot = true),
    WISHLIST(WishlistRoute, R.string.nav_wishlist, Icons.Rounded.Favorite, opensAtRoot = true),
    SEARCH(SearchRoute(), R.string.nav_search, Icons.Rounded.Search, opensAtRoot = false),
    SETTINGS(SettingsRoute, R.string.nav_settings, Icons.Rounded.Settings, opensAtRoot = true),
}
