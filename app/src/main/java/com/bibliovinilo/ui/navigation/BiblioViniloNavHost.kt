package com.bibliovinilo.ui.navigation

import androidx.compose.foundation.layout.padding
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
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bibliovinilo.R
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.release.ReleaseDetailScreen
import com.bibliovinilo.ui.scanner.ScannerScreen
import com.bibliovinilo.ui.search.BarcodeResultsScreen
import com.bibliovinilo.ui.search.SearchScreen
import com.bibliovinilo.ui.search.WorkEditionsScreen
import com.bibliovinilo.ui.theme.BiblioPalette


/** Pantallas del flujo de búsqueda que mantienen marcada la pestaña Buscar. */
private val SEARCH_FLOW = listOf(BarcodeResultsRoute::class, WorkEditionsRoute::class, ReleaseDetailRoute::class)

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
                    val selected = currentDestination?.hierarchy?.any { node ->
                        node.hasRoute(destination.route::class) ||
                            // Resultados y ficha se abren desde Buscar.
                            (destination == TopLevelDestination.SEARCH && SEARCH_FLOW.any { node.hasRoute(it) })
                    } == true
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
            composable<SearchRoute> {
                SearchScreen(
                    onScan = { navController.navigate(ScannerRoute) },
                    onOpenRelease = { navController.navigate(ReleaseDetailRoute(it)) },
                    onOpenWork = { candidate ->
                        candidate.workId?.let { navController.navigate(WorkEditionsRoute(it, candidate.title, candidate.artist)) }
                    },
                )
            }
            composable<WorkEditionsRoute> {
                WorkEditionsScreen(
                    onOpenRelease = { navController.navigate(ReleaseDetailRoute(it)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<ScannerRoute> {
                ScannerScreen(
                    onBarcode = { code ->
                        navController.navigate(BarcodeResultsRoute(code)) {
                            popUpTo<ScannerRoute> { inclusive = true }
                        }
                    },
                    // La búsqueda manual (RF-03) vive en la pestaña Buscar.
                    onManualSearch = { navController.popBackStack<SearchRoute>(inclusive = false) },
                    onClose = { navController.popBackStack() },
                )
            }
            composable<BarcodeResultsRoute> {
                BarcodeResultsScreen(
                    onOpenRelease = { externalId, replaceResults ->
                        navController.navigate(ReleaseDetailRoute(externalId)) {
                            // Con un solo resultado el selector no aporta nada: atrás vuelve a Buscar.
                            if (replaceResults) popUpTo<BarcodeResultsRoute> { inclusive = true }
                        }
                    },
                    onManualSearch = { query ->
                        navController.navigate(SearchRoute(query)) {
                            popUpTo<SearchRoute> { inclusive = true }
                        }
                    },
                    onScanAgain = {
                        navController.navigate(ScannerRoute) {
                            popUpTo<BarcodeResultsRoute> { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<ReleaseDetailRoute> {
                ReleaseDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
