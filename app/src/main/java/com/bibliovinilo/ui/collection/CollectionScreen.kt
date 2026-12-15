package com.bibliovinilo.ui.collection

import com.bibliovinilo.ui.export.ExportButton
import com.bibliovinilo.ui.export.WishlistExportDialogs
import com.bibliovinilo.domain.sort.CollectionView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.bibliovinilo.R
import com.bibliovinilo.domain.catalog.groupThousands
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.SectionKey
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.SnackbarMessageEffect
import com.bibliovinilo.ui.theme.BiblioPalette
import java.io.File

/** Qué lista se muestra: cambia textos y colores, no el comportamiento. */
enum class CollectionKind(
    val titleRes: Int,
    val emptyRes: Int,
    val accent: Color,
    val removeTitleRes: Int,
    val removeTextRes: Int,
    val removedRes: Int,
) {
    LIBRARY(
        R.string.nav_library, R.string.library_empty, BiblioPalette.Sage,
        R.string.library_remove_title, R.string.library_remove_text, R.string.library_removed,
    ),
    WISHLIST(
        R.string.nav_wishlist, R.string.wishlist_empty, BiblioPalette.Bubblegum,
        R.string.wishlist_remove_title, R.string.wishlist_remove_text, R.string.wishlist_removed,
    ),
}

@Composable
fun LibraryScreen(onOpenRelease: (externalId: String) -> Unit, viewModel: LibraryViewModel = hiltViewModel()) =
    CollectionRoute(CollectionKind.LIBRARY, viewModel, onOpenRelease)

@Composable
fun WishlistScreen(onOpenRelease: (externalId: String) -> Unit, viewModel: WishlistViewModel = hiltViewModel()) {
    CollectionRoute(
        CollectionKind.WISHLIST,
        viewModel,
        onOpenRelease,
        onMoveToLibrary = viewModel::moveToLibrary,
        onExport = viewModel::startExport,
    )
    val export by viewModel.export.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    WishlistExportDialogs(
        step = export,
        layout = layout,
        onLayoutChange = viewModel::onLayoutChange,
        onSave = viewModel::saveExport,
        onShare = viewModel::shareExport,
        onAcceptNotice = viewModel::acceptShareNotice,
        onCancel = viewModel::cancelExport,
        onShareLaunched = viewModel::shareLaunched,
    )
}

@Composable
private fun CollectionRoute(
    kind: CollectionKind,
    viewModel: CollectionViewModel,
    onOpenRelease: (String) -> Unit,
    onMoveToLibrary: ((CollectionItem) -> Unit)? = null,
    onExport: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val view by viewModel.view.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val pendingRemoval by viewModel.pendingRemoval.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val removed = (message as? CollectionMessage.Removed)?.removed
    SnackbarMessageEffect(
        message = message,
        text = message?.let { messageText(kind, it) },
        snackbar = snackbar,
        onShown = viewModel::messageShown,
        actionLabel = removed?.let { stringResource(R.string.collection_undo) },
        onResult = { undo ->
            if (removed != null) {
                if (undo) viewModel.undoRemove(removed) else viewModel.commitRemoval(removed)
            }
        },
    )
    pendingRemoval?.let { item ->
        RemoveDialog(kind, item, onConfirm = viewModel::confirmRemove, onDismiss = viewModel::cancelRemove)
    }
    Box(Modifier.fillMaxSize()) {
        CollectionContent(
            kind = kind,
            state = state,
            sort = sort,
            query = query,
            onSortChange = viewModel::onSortChange,
            onQueryChange = viewModel::onQueryChange,
            view = view,
            onViewChange = viewModel::onViewChange,
            onOpen = { onOpenRelease(it.externalId) },
            onMoveToLibrary = onMoveToLibrary,
            onRemove = viewModel::requestRemove,
            onExport = onExport,
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun messageText(kind: CollectionKind, message: CollectionMessage): String = when (message) {
    is CollectionMessage.MovedToLibrary -> stringResource(R.string.collection_moved_library, message.title)
    CollectionMessage.MoveFailed -> stringResource(R.string.collection_move_failed)
    is CollectionMessage.Removed -> stringResource(kind.removedRes, message.title)
    CollectionMessage.RemoveFailed -> stringResource(R.string.collection_remove_failed)
    is CollectionMessage.ExportSaved -> stringResource(R.string.export_saved, message.fileName)
    CollectionMessage.ExportFailed -> stringResource(R.string.export_failed)
}

@Composable
private fun dialogButtonColors() = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

/** RF-08: confirmación antes de borrar. */
@Composable
fun RemoveDialog(kind: CollectionKind, item: CollectionItem, onConfirm: () -> Unit, onDismiss: () -> Unit) =
    RemoveDialog(
        kind = kind,
        title = item.title,
        artist = if (item.isVarious) stringResource(R.string.various_artists) else item.artist,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )

/** RF-08: confirmación antes de borrar «[title]» de [artist] de la lista [kind] (también desde la ficha). */
@Composable
fun RemoveDialog(kind: CollectionKind, title: String, artist: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(kind.removeTitleRes)) },
        text = { Text(stringResource(kind.removeTextRes, title, artist)) },
        // Tinta sobre Roble: el Coral por defecto se queda en 2,2:1 (RNF-06).
        confirmButton = {
            TextButton(onClick = onConfirm, colors = dialogButtonColors()) {
                Text(stringResource(R.string.collection_remove_confirm), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = dialogButtonColors()) {
                Text(stringResource(R.string.collection_remove_cancel))
            }
        },
    )
}

/** Etiqueta de la lista para las pruebas de pantalla. */
const val COLLECTION_LIST = "collection_list"

/** Lista compacta de RF-07: contador, filtro, orden, cabeceras de sección y discos. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollectionContent(
    kind: CollectionKind,
    state: CollectionState,
    sort: CollectionSort,
    query: String,
    onSortChange: (CollectionSort) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpen: (CollectionItem) -> Unit,
    modifier: Modifier = Modifier,
    /** Solo en la Wishlist: «Lo tengo» y deslizar hacia la derecha (RF-09). */
    onMoveToLibrary: ((CollectionItem) -> Unit)? = null,
    /** Deslizar hacia la izquierda o la acción «Borrar» de TalkBack (RF-08). */
    onRemove: (CollectionItem) -> Unit = {},
    view: CollectionView = CollectionView.SHELF,
    onViewChange: (CollectionView) -> Unit = {},
    /** Solo en la Wishlist: «Exportar PDF» (RF-15). */
    onExport: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                stringResource(kind.titleRes),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (state is CollectionState.Loaded && onExport != null) {
                ExportButton(onExport)
            }
            if (state is CollectionState.Loaded) {
                Text(
                    countText(state),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        when (state) {
            CollectionState.Loading -> Unit
            CollectionState.Empty -> EmptyState(stringResource(kind.emptyRes), labelColor = kind.accent)
            is CollectionState.Loaded -> {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(stringResource(R.string.collection_filter)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.collection_filter_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                )
                Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SortChips(sort, onSortChange, Modifier.weight(1f))
                    ViewToggle(view, onViewChange)
                }
                if (state.shown == 0) {
                    EmptyState(stringResource(R.string.collection_no_matches, query.trim()), labelColor = BiblioPalette.Sky)
                } else {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Ancho útil de la balda: los márgenes de ShelfRow (20 + 6 dp a cada lado).
                    val columns = ((maxWidth - 52.dp) / SHELF_SLOT_MIN_WIDTH).toInt().coerceAtLeast(2)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag(COLLECTION_LIST),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        state.sections.forEach { section ->
                            stickyHeader(key = "header-${section.key}", contentType = "header") {
                                SectionTitle(sectionLabel(section.key))
                            }
                            if (view == CollectionView.SHELF) {
                                items(section.shelves(columns), key = { it.key }, contentType = { "shelf" }) { shelf ->
                                    ShelfRow(
                                        shelf,
                                        columns,
                                        onOpen = onOpen,
                                        onRemove = onRemove,
                                        onMoveToLibrary = onMoveToLibrary,
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                                return@forEach
                            }
                            items(section.items, key = { it.releaseId }, contentType = { "item" }) { item ->
                                SwipeableRow(item, onMove = onMoveToLibrary, onRemove = onRemove, Modifier.animateItem()) {
                                    CollectionRow(
                                        item,
                                        onClick = { onOpen(item) },
                                        onRemove = { onRemove(item) },
                                        onMoveToLibrary = onMoveToLibrary?.let { move -> { move(item) } },
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

/** Cambia entre Estantería y Lista (RF-07); el icono muestra la vista a la que se pasa. */
@Composable
private fun ViewToggle(view: CollectionView, onViewChange: (CollectionView) -> Unit) {
    val toList = view == CollectionView.SHELF
    IconButton(onClick = { onViewChange(if (toList) CollectionView.LIST else CollectionView.SHELF) }) {
        Icon(
            if (toList) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
            contentDescription = stringResource(if (toList) R.string.collection_view_list else R.string.collection_view_shelf),
        )
    }
}

@Composable
private fun countText(state: CollectionState.Loaded): String =
    if (state.shown == state.total) {
        pluralStringResource(R.plurals.collection_count, state.total, groupThousands(state.total.toLong()))
    } else {
        stringResource(R.string.collection_count_filtered, groupThousands(state.shown.toLong()), groupThousands(state.total.toLong()))
    }

/** Artista, año ↑/↓ (al volver a pulsar «Año» cambia el sentido) y título (RF-07, P-05). */
@Composable
private fun SortChips(sort: CollectionSort, onSortChange: (CollectionSort) -> Unit, modifier: Modifier = Modifier) {
    val byYear = sort == CollectionSort.YEAR_ASC || sort == CollectionSort.YEAR_DESC
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SortChip(stringResource(R.string.sort_artist), sort == CollectionSort.ARTIST) { onSortChange(CollectionSort.ARTIST) }
        SortChip(
            stringResource(if (sort == CollectionSort.YEAR_DESC) R.string.sort_year_desc else R.string.sort_year_asc),
            byYear,
        ) {
            onSortChange(if (sort == CollectionSort.YEAR_ASC) CollectionSort.YEAR_DESC else CollectionSort.YEAR_ASC)
        }
        SortChip(stringResource(R.string.sort_title), sort == CollectionSort.TITLE) { onSortChange(CollectionSort.TITLE) }
    }
}

@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = MaterialTheme.shapes.extraLarge,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun sectionLabel(key: SectionKey): String = when (key) {
    is SectionKey.Letter -> key.letter.toString()
    SectionKey.NumberOrSymbol -> "#"
    is SectionKey.Year -> key.year.toString()
    // «Años 70», pero «Años 2000» y «Años 2010» para no confundirlos con los del siglo pasado.
    is SectionKey.Decade -> stringResource(
        R.string.section_decade,
        if (key.startYear in 1900..1999) (key.startYear % 100).toString().padStart(2, '0') else key.startYear.toString(),
    )
    SectionKey.NoYear -> stringResource(R.string.section_no_year)
}

/**
 * Deslizar una fila: hacia la izquierda pide borrarla (RF-08, con confirmación); hacia la
 * derecha, solo en la Wishlist, la pasa a la Biblioteca (RF-09).
 */
@Composable
private fun SwipeableRow(
    item: CollectionItem,
    onMove: ((CollectionItem) -> Unit)?,
    onRemove: (CollectionItem) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.currentValue) {
        val value = state.currentValue
        if (value != SwipeToDismissBoxValue.Settled) {
            // La acción va antes: al devolver la fila cambia currentValue y este efecto se cancela.
            if (value == SwipeToDismissBoxValue.StartToEnd) onMove?.invoke(item) else onRemove(item)
            // Y la fila vuelve a su sitio en el acto: la lista guarda este estado por disco y, si
            // el disco vuelve (p. ej. con «Deshacer»), lo recuperaría deslizado y repetiría la
            // acción (fallo encontrado en la prueba manual de T-43).
            state.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = onMove != null,
        modifier = modifier,
        backgroundContent = {
            val removing = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                // Solo decorativo: «Lo tengo» y la acción «Borrar» de la fila son lo accesible.
                Modifier.fillMaxSize()
                    .background(if (removing) BiblioPalette.Coral else BiblioPalette.Sage)
                    .padding(horizontal = 24.dp)
                    .clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp, if (removing) Alignment.End else Alignment.Start),
            ) {
                if (removing) {
                    // Tinta sobre Coral: el crema no llega al contraste AA (RNF-06).
                    Text(stringResource(R.string.collection_remove), style = MaterialTheme.typography.titleMedium, color = BiblioPalette.Ink)
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = BiblioPalette.Ink)
                } else {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = BiblioPalette.Cream)
                    Text(stringResource(R.string.collection_got_it), style = MaterialTheme.typography.titleMedium, color = BiblioPalette.Cream)
                }
            }
        },
    ) {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() }
    }
}

/**
 * Lista compacta: miniatura + artista + título + año (RF-07). En la Wishlist el año pasa
 * junto al artista para dejar sitio a «Lo tengo» (RF-09).
 */
@Composable
private fun CollectionRow(
    item: CollectionItem,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveToLibrary: (() -> Unit)? = null,
) {
    val artist = if (item.isVarious) stringResource(R.string.various_artists) else item.artist
    val removeLabel = stringResource(R.string.collection_remove)
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            // Alternativa accesible al deslizamiento (TalkBack: acciones).
            .semantics { customActions = listOf(CustomAccessibilityAction(removeLabel) { onRemove(); true }) }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AsyncImage(
            model = item.coverPath?.let(::File) ?: item.thumbUrl,
            contentDescription = null,
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            error = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            fallback = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small),
        )
        Column(Modifier.weight(1f)) {
            Text(
                if (onMoveToLibrary != null && item.year != null) "$artist · ${item.year}" else artist,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onMoveToLibrary != null) {
            FilledTonalButton(
                onClick = onMoveToLibrary,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = BiblioPalette.Sage,
                    contentColor = BiblioPalette.Cream,
                ),
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.collection_got_it), modifier = Modifier.padding(start = 6.dp))
            }
        } else {
            item.year?.let {
                Text(it.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
