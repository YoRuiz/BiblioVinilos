package com.bibliovinilo.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bibliovinilo.R
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.scanner.ScannerScreen
import com.bibliovinilo.ui.theme.BiblioPalette

/** Resultado del escáner para la pantalla de búsqueda. */
private const val SCANNED_BARCODE_KEY = "scanned_barcode"

@Composable
fun BiblioViniloNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.hasRoute(ScannerRoute::class) != true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentDestination?.hierarchy
                        ?.any { it.hasRoute(destination.route::class) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(stringResource(destination.labelRes)) },
                        // Texto siempre en Tinta/Crema para contraste AA (RNF-06).
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = LibraryRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            // Pantallas provisionales hasta T-32 y T-50.
            composable<LibraryRoute> {
                EmptyState(stringResource(R.string.library_empty))
            }
            composable<WishlistRoute> {
                EmptyState(stringResource(R.string.wishlist_empty), labelColor = BiblioPalette.Bubblegum)
            }
            composable<SearchRoute> { entry ->
                // Provisional hasta T-31/T-32: muestra el último código leído.
                val lastCode by entry.savedStateHandle.getStateFlow<String?>(SCANNED_BARCODE_KEY, null)
                    .collectAsStateWithLifecycle()
                EmptyState(
                    message = lastCode?.let { stringResource(R.string.search_last_code, it) }
                        ?: stringResource(R.string.search_placeholder),
                    labelColor = BiblioPalette.Sky,
                    action = {
                        PillButton(
                            text = stringResource(R.string.search_scan),
                            onClick = { navController.navigate(ScannerRoute) },
                            icon = Icons.Rounded.QrCodeScanner,
                        )
                    },
                )
            }
            composable<ScannerRoute> {
                ScannerScreen(
                    onBarcode = { code ->
                        navController.previousBackStackEntry?.savedStateHandle?.set(SCANNED_BARCODE_KEY, code)
                        navController.popBackStack()
                    },
                    // La búsqueda manual (RF-03) vive en la pestaña Buscar.
                    onManualSearch = { navController.popBackStack(SearchRoute, inclusive = false) },
                    onClose = { navController.popBackStack() },
                )
            }
        }
    }
}
