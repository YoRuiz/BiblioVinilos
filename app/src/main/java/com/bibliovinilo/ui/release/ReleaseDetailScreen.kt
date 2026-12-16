package com.bibliovinilo.ui.release

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.bibliovinilo.R
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.RemovedRelease
import com.bibliovinilo.ui.collection.CollectionKind
import com.bibliovinilo.ui.collection.RemoveDialog
import androidx.compose.material.icons.rounded.Delete
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.CreditLine
import com.bibliovinilo.domain.catalog.IdentifierLine
import com.bibliovinilo.domain.catalog.TrackGroup
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.domain.catalog.cleanCatalogMarkup
import com.bibliovinilo.domain.catalog.countryLabel
import com.bibliovinilo.domain.catalog.creditLines
import com.bibliovinilo.domain.catalog.extractParticularities
import com.bibliovinilo.domain.catalog.formatSummary
import com.bibliovinilo.domain.catalog.groupTracks
import com.bibliovinilo.domain.catalog.identifierLines
import com.bibliovinilo.domain.catalog.parseVinylColor
import com.bibliovinilo.domain.catalog.releaseDateLabel
import com.bibliovinilo.ui.components.SnackbarMessageEffect
import com.bibliovinilo.ui.components.EmptyState
import com.bibliovinilo.ui.components.PillButton
import com.bibliovinilo.ui.components.PillButtonStyle
import com.bibliovinilo.ui.search.messageRes
import com.bibliovinilo.ui.theme.BiblioPalette

@Composable
fun ReleaseDetailScreen(
    onBack: () -> Unit,
    onView3d: (source: CatalogSourceId, externalId: String) -> Unit = { _, _ -> },
    viewModel: ReleaseDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val confirmingRemoval by viewModel.confirmingRemoval.collectAsStateWithLifecycle()
    val openUrl by viewModel.openUrl.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    // RF-11: un Intent normal; la app de Spotify recoge open.spotify.com si está instalada, si no el navegador.
    LaunchedEffect(openUrl) {
        openUrl?.let { url ->
            viewModel.urlOpened()
            runCatching { uriHandler.openUri(url) }
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val loaded = state as? ReleaseDetailState.Loaded
    DetailMessageEffect(
        message,
        snackbar,
        onShown = viewModel::messageShown,
        removed = viewModel.lastRemoved,
        title = loaded?.detail?.title.orEmpty(),
        onRemovalResult = { removed, undo -> if (undo) viewModel.undoRemove(removed) else viewModel.commitRemoval(removed) },
    )
    if (confirmingRemoval && loaded != null && loaded.status != ListStatus.NONE) {
        RemoveDialog(
            kind = if (loaded.status == ListStatus.LIBRARY) CollectionKind.LIBRARY else CollectionKind.WISHLIST,
            title = loaded.detail.title,
            artist = loaded.detail.artistDisplay,
            onConfirm = viewModel::confirmRemove,
            onDismiss = viewModel::cancelRemove,
        )
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            when (val current = state) {
                ReleaseDetailState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
                is ReleaseDetailState.Failed -> EmptyState(
                    message = stringResource(current.reason.messageRes()),
                    labelColor = BiblioPalette.Coral,
                    action = { PillButton(stringResource(R.string.action_retry), viewModel::retry, icon = Icons.Rounded.Refresh) },
                )
                is ReleaseDetailState.Loaded -> ReleaseDetailContent(
                    detail = current.detail,
                    status = current.status,
                    onOpenSource = { url -> uriHandler.openUri(url) },
                    saving = current.saving,
                    onAddToLibrary = viewModel::addToLibrary,
                    onAddToWishlist = viewModel::addToWishlist,
                    onRemove = viewModel::requestRemove,
                    onView3d = { onView3d(current.detail.source, current.detail.externalId) },
                    openingSpotify = current.openingSpotify,
                    onOpenSpotify = viewModel::openSpotify,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/**
 * Muestra el aviso una vez y lo da por visto. El aviso se lanza en un ámbito propio: al darlo
 * por visto el mensaje pasa a `null` y eso no debe cancelar el que se está mostrando.
 */
@Composable
fun DetailMessageEffect(
    message: DetailMessage?,
    snackbar: SnackbarHostState,
    onShown: () -> Unit,
    /** Con [DetailMessage.REMOVED]: lo borrado, para ofrecer «Deshacer» (RF-08). */
    removed: RemovedRelease? = null,
    title: String = "",
    onRemovalResult: (RemovedRelease, undo: Boolean) -> Unit = { _, _ -> },
) {
    val undoable = removed.takeIf { message == DetailMessage.REMOVED }
    val text = when {
        message == null -> null
        undoable != null -> stringResource(
            if (undoable.from == ListStatus.LIBRARY) R.string.library_removed else R.string.wishlist_removed,
            title,
        )
        else -> message.textRes()?.let { stringResource(it) }
    }
    SnackbarMessageEffect(
        message,
        text,
        snackbar,
        onShown,
        actionLabel = undoable?.let { stringResource(R.string.collection_undo) },
        onResult = { undo -> undoable?.let { onRemovalResult(it, undo) } },
    )
}

/** Texto fijo del aviso; `null` para [DetailMessage.REMOVED], que nombra el disco. */
private fun DetailMessage.textRes(): Int? = when (this) {
    DetailMessage.ADDED_TO_LIBRARY -> R.string.release_added_library
    DetailMessage.MOVED_TO_LIBRARY -> R.string.release_moved_library
    DetailMessage.ADDED_TO_WISHLIST -> R.string.release_added_wishlist
    DetailMessage.ALREADY_OWNED -> R.string.release_already_owned
    DetailMessage.ALREADY_IN_WISHLIST -> R.string.release_already_wishlist
    DetailMessage.SAVE_FAILED -> R.string.release_save_failed
    DetailMessage.REMOVE_FAILED -> R.string.collection_remove_failed
    DetailMessage.REMOVED -> null
}

/** Contenido de la ficha (RF-04): disco, edición, particularidades, canciones, créditos y fuente. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReleaseDetailContent(
    detail: ReleaseDetail,
    status: ListStatus,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
    saving: Boolean = false,
    onAddToLibrary: () -> Unit = {},
    onAddToWishlist: () -> Unit = {},
    onRemove: () -> Unit = {},
    onView3d: () -> Unit = {},
    openingSpotify: Boolean = false,
    onOpenSpotify: () -> Unit = {},
) {
    val info = remember(detail) { ReleaseInfo.of(detail) }
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(RELEASE_DETAIL_LIST),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // RF-10: el visor 3D solo para discos guardados (usa la portada guardada en el móvil).
        item(key = "gallery") { Gallery(detail, onView3d = onView3d.takeIf { status != ListStatus.NONE }) }
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(detail.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                Text(detail.artistDisplay, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                yearsLine(detail.year, detail.originalYear)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                if (detail.source == CatalogSourceId.DISCOGS) detail.sourceUrl?.let { DiscogsAttribution(it) }
                AnimatedStatusPill(status, Modifier.padding(top = 6.dp))
            }
        }
        item(key = "actions") {
            ListButtons(status, saving, onAddToLibrary, onAddToWishlist, onRemove)
        }
        if (info.particularities.isNotEmpty()) {
            item(key = "particularities") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    info.particularities.forEachIndexed { index, text ->
                        ParticularityChip(text, dotHex = info.vinylHex.takeIf { index == 0 })
                    }
                }
            }
        }
        item(key = "edition") {
            Section(stringResource(R.string.release_section_edition)) {
                info.country?.let { Field(stringResource(R.string.release_country), it) }
                if (detail.labels.isNotEmpty()) {
                    Field(
                        stringResource(R.string.release_labels),
                        detail.labels.joinToString("\n") { listOfNotNull(it.name, it.catalogNumber).joinToString(" · ") },
                    )
                }
                info.format?.let { Field(stringResource(R.string.release_format), it) }
                info.released?.let { Field(stringResource(R.string.release_released), it) }
                if (detail.barcodes.isNotEmpty()) {
                    Field(stringResource(R.string.release_barcodes), detail.barcodes.joinToString("\n"))
                }
            }
        }
        val groups = info.trackGroups
        if (groups.isNotEmpty()) {
            item(key = "tracks") {
                Section(stringResource(R.string.release_section_tracks)) {
                    groups.forEach { group ->
                        group.title?.let {
                            Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 4.dp))
                        }
                        group.tracks.forEach { track ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(track.position, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(44.dp))
                                Text(track.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                track.duration?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (detail.genres.isNotEmpty() || detail.styles.isNotEmpty()) {
            item(key = "genres") {
                Section(stringResource(R.string.release_section_genres)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        (detail.genres + detail.styles).distinct().forEach { TagChip(it) }
                    }
                }
            }
        }
        if (info.credits.isNotEmpty()) {
            item(key = "credits") {
                Section(stringResource(R.string.release_section_credits)) {
                    ExpandableList(info.credits, visible = CREDITS_VISIBLE) { line -> Field(line.role, line.names) }
                }
            }
        }
        info.notes?.let { notes ->
            item(key = "notes") {
                Section(stringResource(R.string.release_section_notes)) { ExpandableText(notes) }
            }
        }
        if (info.identifiers.isNotEmpty()) {
            item(key = "identifiers") {
                Section(stringResource(R.string.release_section_identifiers)) {
                    ExpandableList(info.identifiers, visible = IDENTIFIERS_VISIBLE) { line ->
                        Field(listOfNotNull(line.label, line.description).joinToString(" · "), line.value)
                    }
                }
            }
        }
        // Enlaces externos: Spotify (RF-11) y la fuente de los datos (RF-04).
        item(key = "links") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton(
                    text = stringResource(if (openingSpotify) R.string.release_spotify_finding else R.string.release_open_spotify),
                    onClick = onOpenSpotify,
                    style = PillButtonStyle.Outlined,
                    icon = Icons.Rounded.Album,
                    enabled = !openingSpotify,
                    modifier = Modifier.testTag(SPOTIFY_BUTTON),
                )
                detail.sourceUrl?.let { url ->
                    PillButton(
                        text = stringResource(
                            R.string.release_view_on,
                            stringResource(if (detail.source == CatalogSourceId.DISCOGS) R.string.source_discogs else R.string.source_musicbrainz),
                        ),
                        onClick = { onOpenSource(url) },
                        style = PillButtonStyle.Outlined,
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    )
                }
            }
        }
    }
}

/** Etiqueta de la lista de la ficha, para las pruebas de pantalla. */
const val RELEASE_DETAIL_LIST = "release_detail_list"
const val SPOTIFY_BUTTON = "spotify_button"

private const val CREDITS_VISIBLE = 6
private const val IDENTIFIERS_VISIBLE = 4
private const val NOTES_LINES = 6

/** Portada y, si hay más imágenes (contraportada, galería), se pasan deslizando. */
@Composable
private fun Gallery(detail: ReleaseDetail, onView3d: (() -> Unit)?) {
    val images = remember(detail) { detail.images.sortedBy { if (it.type == "primary") 0 else 1 } }
    val pager = rememberPagerState { images.size.coerceAtLeast(1) }
    Box {
        HorizontalPager(pager, pageSpacing = 12.dp, modifier = Modifier.fillMaxWidth().aspectRatio(1f)) { page ->
            AsyncImage(
                model = images.getOrNull(page)?.url,
                contentDescription = if (page == 0) stringResource(R.string.release_cover, detail.title) else null,
                placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
                error = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
                fallback = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentScale = if (page == 0) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        onView3d?.let { open ->
            PillButton(
                text = stringResource(R.string.viewer_open),
                onClick = open,
                style = PillButtonStyle.Tonal,
                icon = Icons.Rounded.ViewInAr,
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
            )
        }
        if (images.size > 1) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
            ) {
                Text(
                    stringResource(R.string.release_gallery_position, pager.currentPage + 1, images.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** "Edición de 2016 · Original de 1973", o solo el año si es la original. */
@Composable
private fun yearsLine(year: Int?, originalYear: Int?): String? = when {
    year == null && originalYear == null -> null
    year == null -> stringResource(R.string.release_original_year, originalYear ?: 0)
    originalYear == null || originalYear == year -> stringResource(R.string.release_edition_year, year)
    else -> stringResource(R.string.release_years, year, originalYear)
}

/**
 * Botones de RF-05, RF-06 y RF-08 según dónde esté la edición:
 * - en ninguna lista: añadir a la Biblioteca o a la Wishlist;
 * - en la Wishlist: solo a la Biblioteca, que la mueve (RF-09); no se ofrece repetir (R-01);
 * - en la Biblioteca: no se ofrece añadirla otra vez (R-01); «Añadir a la wishlist» avisa
 *   «Ya lo tienes» sin añadir (R-03);
 * - guardada en una lista: «Borrar de …» (RF-08), con confirmación y «Deshacer».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListButtons(
    status: ListStatus,
    saving: Boolean,
    onAddToLibrary: () -> Unit,
    onAddToWishlist: () -> Unit,
    onRemove: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (status != ListStatus.LIBRARY) {
            PillButton(stringResource(R.string.release_add_library), onAddToLibrary, icon = Icons.Rounded.LibraryMusic, enabled = !saving)
        }
        if (status != ListStatus.WISHLIST) {
            PillButton(
                stringResource(R.string.release_add_wishlist),
                onAddToWishlist,
                style = if (status == ListStatus.LIBRARY) PillButtonStyle.Outlined else PillButtonStyle.Tonal,
                icon = Icons.Rounded.Favorite,
                enabled = !saving,
            )
        }
        // RF-08: borrar a la vista, además de los gestos de las listas.
        if (status != ListStatus.NONE) {
            PillButton(
                stringResource(if (status == ListStatus.LIBRARY) R.string.release_remove_library else R.string.release_remove_wishlist),
                onRemove,
                style = PillButtonStyle.Outlined,
                icon = Icons.Rounded.Delete,
                enabled = !saving,
            )
        }
    }
}

/** «Data provided by Discogs» enlazado a la edición, como exigen los términos de la API (ADR-005). */
@Composable
private fun DiscogsAttribution(url: String) {
    Text(
        buildAnnotatedString {
            withLink(LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)))) {
                append(stringResource(R.string.discogs_attribution))
            }
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** El indicador entra con un rebote ligero al añadir la edición (§5: microanimaciones optimistas). */
@Composable
private fun AnimatedStatusPill(status: ListStatus, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(status) }
    if (status != ListStatus.NONE) shown = status
    AnimatedVisibility(
        visible = status != ListStatus.NONE,
        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        StatusPill(shown)
    }
}

@Composable
private fun StatusPill(status: ListStatus, modifier: Modifier = Modifier) {
    val (text, color, icon) = when (status) {
        ListStatus.LIBRARY -> Triple(R.string.release_in_library, BiblioPalette.Sage, Icons.Rounded.LibraryMusic)
        ListStatus.WISHLIST -> Triple(R.string.release_in_wishlist, BiblioPalette.Bubblegum, Icons.Rounded.Favorite)
        ListStatus.NONE -> return
    }
    val content = if (status == ListStatus.LIBRARY) Color.White else BiblioPalette.Ink
    Surface(color = color, contentColor = content, shape = CircleShape, modifier = modifier) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(text), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ParticularityChip(text: String, dotHex: String?) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            dotHex?.let { hex ->
                Box(
                    Modifier.size(12.dp).clip(CircleShape)
                        .background(Color(hex.toColorInt()))
                        .border(1.dp, MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f), CircleShape),
                )
                Spacer(Modifier.size(8.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun TagChip(text: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun <T> ColumnScope.ExpandableList(items: List<T>, visible: Int, row: @Composable (T) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    (if (expanded) items else items.take(visible)).forEach { row(it) }
    if (items.size > visible) {
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.Start)) {
            Text(
                if (expanded) stringResource(R.string.release_show_less) else stringResource(R.string.release_show_all, items.size),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ColumnScope.ExpandableText(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by remember { mutableStateOf(false) }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = if (expanded) Int.MAX_VALUE else NOTES_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
    )
    if (overflows || expanded) {
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.Start)) {
            Text(
                stringResource(if (expanded) R.string.release_show_less else R.string.release_read_more),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Textos derivados de la ficha, calculados una vez por edición. */
private data class ReleaseInfo(
    val country: String?,
    val format: String?,
    val released: String?,
    val particularities: List<String>,
    val vinylHex: String?,
    val trackGroups: List<TrackGroup>,
    val credits: List<CreditLine>,
    val notes: String?,
    val identifiers: List<IdentifierLine>,
) {
    companion object {
        fun of(detail: ReleaseDetail): ReleaseInfo {
            val color = parseVinylColor(detail.formats)
            val notes = cleanCatalogMarkup(detail.notes)
            return ReleaseInfo(
                country = countryLabel(detail.country),
                format = formatSummary(detail.formats),
                released = releaseDateLabel(detail.released),
                particularities = extractParticularities(detail.formats, notes),
                vinylHex = color.hex.takeUnless { color.isDefaultBlack || color.finish == VinylFinish.PICTURE },
                trackGroups = groupTracks(detail.tracklist),
                credits = creditLines(detail.credits),
                notes = notes,
                identifiers = identifierLines(detail.identifiers),
            )
        }

    }
}
