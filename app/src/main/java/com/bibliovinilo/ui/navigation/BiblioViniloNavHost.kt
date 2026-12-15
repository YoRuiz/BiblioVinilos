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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bibliovinilo.ui.release.ReleaseDetailScreen
import com.bibliovinilo.ui.scanner.ScannerScreen
import com.bibliovinilo.ui.search.BarcodeResultsScreen
import com.bibliovinilo.ui.collection.LibraryScreen
import com.bibliovinilo.ui.collection.WishlistScreen
import com.bibliovinilo.domain.TokenStatus
import com.bibliovinilo.ui.search.SearchScreen
import com.bibliovinilo.ui.welcome.TokenRejectedBanner
import com.bibliovinilo.ui.settings.SettingsScreen
import com.bibliovinilo.ui.welcome.TokenScreen
import com.bibliovinilo.ui.viewer.VinylViewerScreen
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.ui.search.WorkEditionsScreen



/**
 * Cambia a la pestaña [destination]. Cada pestaña guarda su pila al dejarla (la lista conserva
 * orden, vista y filtro), pero si la pestaña se abre en su raíz se quita la ficha que quedara
 * encima: la Biblioteca y la Wishlist vuelven siempre a la lista.
 */
internal fun NavController.openTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    if (destination.opensAtRoot) popBackStack(destination.route, inclusive = false)
}

/** Pantallas a pantalla completa, sin barra inferior. */
private val FULL_SCREEN = listOf(ScannerRoute::class, WelcomeRoute::class, TokenRoute::class, VinylViewerRoute::class)

@Composable
fun BiblioViniloNavHost(appViewModel: AppViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val tokenStatus by appViewModel.tokenStatus.collectAsStateWithLifecycle()
    // RF-14: sin token se empieza por la bienvenida. Se decide una vez, al crear el grafo.
    val startDestination: Any = remember { if (tokenStatus == TokenStatus.MISSING) WelcomeRoute else LibraryRoute }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // La pestaña marcada es la última principal visitada: la ficha abierta desde la Biblioteca
    // deja marcada la Biblioteca, y los resultados y la ficha abiertos desde Buscar, Buscar.
    // Al cambiar de pestaña se vuelve a la raíz, así que coincide con la pila.
    var selectedTab by rememberSaveable { mutableStateOf(TopLevelDestination.LIBRARY) }
    TopLevelDestination.entries.firstOrNull { currentDestination?.hasRoute(it.route::class) == true }
        ?.let { if (it != selectedTab) selectedTab = it }
    val showBottomBar = FULL_SCREEN.none { currentDestination?.hasRoute(it) == true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = destination == selectedTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navController.openTab(destination) },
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
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<WelcomeRoute> {
                TokenScreen(
                    firstUse = true,
                    onDone = {
                        navController.navigate(LibraryRoute) { popUpTo<WelcomeRoute> { inclusive = true } }
                    },
                )
            }
            composable<TokenRoute> {
                TokenScreen(
                    firstUse = false,
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<LibraryRoute> {
                LibraryScreen(onOpenRelease = { navController.navigate(ReleaseDetailRoute(it)) })
            }
            composable<WishlistRoute> {
                WishlistScreen(onOpenRelease = { navController.navigate(ReleaseDetailRoute(it)) })
            }
            composable<SettingsRoute> {
                SettingsScreen(onChangeToken = { navController.navigate(TokenRoute) })
            }
            composable<SearchRoute> {
                Column {
                    // RF-14: Discogs ha rechazado el token guardado; la colección sigue disponible.
                    if (tokenStatus == TokenStatus.REJECTED) {
                        TokenRejectedBanner(onFix = { navController.navigate(TokenRoute) })
                    }
                    SearchScreen(
                        onScan = { navController.navigate(ScannerRoute) },
                        onOpenRelease = { navController.navigate(ReleaseDetailRoute(it)) },
                        onOpenWork = { candidate ->
                            candidate.workId?.let { navController.navigate(WorkEditionsRoute(it, candidate.title, candidate.artist)) }
                        },
                    )
                }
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
                ReleaseDetailScreen(
                    onBack = { navController.popBackStack() },
                    onView3d = { source, externalId -> navController.navigate(VinylViewerRoute(source.name, externalId)) },
                )
            }
            composable<VinylViewerRoute> {
                VinylViewerScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
