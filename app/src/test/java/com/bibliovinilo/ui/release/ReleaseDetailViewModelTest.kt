package com.bibliovinilo.ui.release

import androidx.lifecycle.SavedStateHandle
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.CollectionActions
import com.bibliovinilo.domain.CollectionStatusReader
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.RemovedRelease
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.ui.search.SearchFailure
import com.bibliovinilo.domain.spotify.SpotifyLink
import com.bibliovinilo.domain.spotify.SpotifyLinkResolver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** T-40 / RF-04: ficha del catálogo e indicador de si ya está en Biblioteca o Wishlist. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReleaseDetailViewModelTest {

    private val detail = ReleaseDetail(
        source = CatalogSourceId.DISCOGS, externalId = "9287809", masterId = "10362",
        title = "The Dark Side Of The Moon", artistDisplay = "Pink Floyd", isVarious = false,
        year = 2016, originalYear = 1973, country = "Europe", released = "2016-11-04",
        labels = emptyList(), barcodes = emptyList(), identifiers = emptyList(), formats = emptyList(),
        genres = emptyList(), styles = emptyList(), tracklist = emptyList(), credits = emptyList(),
        notes = null, images = emptyList(), sourceUrl = null, rawJson = "{}",
    )

    private class FakeCatalog(var error: CatalogException? = null, private val detail: ReleaseDetail) : CatalogProvider {
        val asked = mutableListOf<String>()
        override suspend fun searchByBarcode(code: String) = emptyList<com.bibliovinilo.domain.catalog.ReleaseSummary>()
        override suspend fun searchByText(query: String, catno: String?, after: PageToken?) = CatalogPage.EMPTY
        override suspend fun getWorkEditions(workId: String, after: PageToken?) = CatalogPage.EMPTY
        override suspend fun getRelease(externalId: String): ReleaseDetail {
            asked += externalId
            error?.let { throw it }
            return detail
        }
    }

    private val status = MutableStateFlow(ListStatus.NONE)
    private val statusAsked = mutableListOf<Pair<CatalogSourceId, String>>()
    private val reader = CollectionStatusReader { source, id ->
        statusAsked += source to id
        status
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeActions : CollectionActions {
        var library: AddToLibraryResult = AddToLibraryResult.Added
        var wishlist: AddToWishlistResult = AddToWishlistResult.Added
        var error: Exception? = null
        val saved = mutableListOf<String>()
        override suspend fun addToLibrary(detail: ReleaseDetail): AddToLibraryResult {
            error?.let { throw it }
            saved += "library:" + detail.externalId
            return library
        }
        override suspend fun addToWishlist(detail: ReleaseDetail): AddToWishlistResult {
            error?.let { throw it }
            saved += "wishlist:" + detail.externalId
            return wishlist
        }

        /** Lista en la que está la edición, para [remove]. */
        var savedIn: ListStatus = ListStatus.LIBRARY
        override suspend fun remove(source: CatalogSourceId, externalId: String): RemovedRelease? {
            error?.let { throw it }
            saved += "remove:" + externalId
            return RemovedRelease("r-" + externalId, savedIn).takeIf { savedIn != ListStatus.NONE }
        }
        override suspend fun undoRemove(removed: RemovedRelease) {
            saved += "undo:" + removed.releaseId
        }
        override suspend fun commitRemoval(removed: RemovedRelease) {
            saved += "commit:" + removed.releaseId
        }
    }

    private val actions = FakeActions()

    /** El enlace de Spotify llega cuando el test lo decide; mientras, la ficha no lo tiene (RF-11). */
    private val spotifyLink = CompletableDeferred<SpotifyLink>()
    private val spotify = SpotifyLinkResolver { spotifyLink.await() }

    private fun viewModel(catalog: CatalogProvider) =
        ReleaseDetailViewModel(SavedStateHandle(mapOf("externalId" to "9287809")), catalog, reader, actions, spotify)

    // RF-11 · Escenario: Álbum encontrado
    @Test
    fun `open in Spotify opens the album once it is known`() {
        val vm = viewModel(FakeCatalog(detail = detail))
        val album = SpotifyLink.Album("https://open.spotify.com/album/4LH4d3cOWNNsVw41Gqt2kv")
        spotifyLink.complete(album)
        assertEquals(album, (vm.state.value as ReleaseDetailState.Loaded).spotify)

        vm.openSpotify()
        assertEquals(album.url, vm.openUrl.value)
        vm.urlOpened()
        assertEquals(null, vm.openUrl.value)
    }

    // RF-11 · Escenario: Álbum no encontrado (pulsado antes de terminar la búsqueda)
    @Test
    fun `tapping before the link is known waits and then opens it`() {
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.openSpotify()
        assertEquals(true, (vm.state.value as ReleaseDetailState.Loaded).openingSpotify)
        assertEquals(null, vm.openUrl.value)

        val search = SpotifyLink.Search("https://open.spotify.com/search/Pink%20Floyd%20The%20Dark%20Side%20Of%20The%20Moon")
        spotifyLink.complete(search)
        assertEquals(search.url, vm.openUrl.value)
        assertEquals(false, (vm.state.value as ReleaseDetailState.Loaded).openingSpotify)
    }

    @Test
    fun `the record sheet shows whether the edition is already in a list`() {
        val vm = viewModel(FakeCatalog(detail = detail))
        assertEquals(ReleaseDetailState.Loaded(detail, ListStatus.NONE), vm.state.value)
        assertEquals(listOf(CatalogSourceId.DISCOGS to "9287809"), statusAsked)

        status.value = ListStatus.LIBRARY
        assertEquals(ListStatus.LIBRARY, (vm.state.value as ReleaseDetailState.Loaded).status)
        status.value = ListStatus.WISHLIST
        assertEquals(ListStatus.WISHLIST, (vm.state.value as ReleaseDetailState.Loaded).status)
    }

    @Test
    fun `a failure can be retried`() {
        val catalog = FakeCatalog(CatalogException.RateLimited(), detail)
        val vm = viewModel(catalog)
        assertEquals(ReleaseDetailState.Failed(SearchFailure.BUSY), vm.state.value)

        catalog.error = null
        vm.retry()
        assertEquals(ReleaseDetailState.Loaded(detail), vm.state.value)
        assertEquals(listOf("9287809", "9287809"), catalog.asked)
    }

    // RF-05 · Escenario: Añadir edición nueva
    @Test
    fun `adding to the library saves the edition and says so`() {
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.addToLibrary()
        assertEquals(listOf("library:9287809"), actions.saved)
        assertEquals(DetailMessage.ADDED_TO_LIBRARY, vm.message.value)
        assertEquals(false, (vm.state.value as ReleaseDetailState.Loaded).saving)
        vm.messageShown()
        assertEquals(null, vm.message.value)
    }

    // RF-05 · Escenario: La edición está en la Wishlist
    @Test
    fun `adding a wishlist edition to the library moves it`() {
        actions.library = AddToLibraryResult.MovedFromWishlist
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.addToLibrary()
        assertEquals(DetailMessage.MOVED_TO_LIBRARY, vm.message.value)
    }

    // RF-06 · «Ya lo tienes»
    @Test
    fun `an owned edition is not added to the wishlist`() {
        actions.wishlist = AddToWishlistResult.AlreadyOwned
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.addToWishlist()
        assertEquals(DetailMessage.ALREADY_OWNED, vm.message.value)

        actions.wishlist = AddToWishlistResult.Added
        vm.addToWishlist()
        assertEquals(DetailMessage.ADDED_TO_WISHLIST, vm.message.value)
    }

    @Test
    fun `a failed save is reported and the sheet stays usable`() {
        actions.error = IllegalStateException("disco lleno")
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.addToLibrary()
        assertEquals(DetailMessage.SAVE_FAILED, vm.message.value)
        assertEquals(ReleaseDetailState.Loaded(detail), vm.state.value)
    }

    // RF-08 · Escenario: Borrar un disco desde su ficha
    @Test
    fun `removing from the sheet asks first and then offers undo`() {
        status.value = ListStatus.LIBRARY
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.requestRemove()
        assertEquals(true, vm.confirmingRemoval.value)
        assertEquals(emptyList<String>(), actions.saved)

        vm.confirmRemove()
        assertEquals(false, vm.confirmingRemoval.value)
        assertEquals(listOf("remove:9287809"), actions.saved)
        assertEquals(DetailMessage.REMOVED, vm.message.value)
        assertEquals(RemovedRelease("r-9287809", ListStatus.LIBRARY), vm.lastRemoved)
    }

    // RF-08 · Escenario: Deshacer desde la ficha
    @Test
    fun `undo puts the record back and letting the notice go makes it final`() {
        status.value = ListStatus.WISHLIST
        actions.savedIn = ListStatus.WISHLIST
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.requestRemove()
        vm.confirmRemove()
        val removed = requireNotNull(vm.lastRemoved)
        assertEquals(ListStatus.WISHLIST, removed.from)
        vm.undoRemove(removed)
        vm.commitRemoval(removed)
        assertEquals(listOf("remove:9287809", "undo:r-9287809", "commit:r-9287809"), actions.saved)
    }

    // RF-08 · Escenario: Cancelar
    @Test
    fun `cancelling keeps the record`() {
        status.value = ListStatus.WISHLIST
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.requestRemove()
        vm.cancelRemove()
        assertEquals(false, vm.confirmingRemoval.value)
        assertEquals(emptyList<String>(), actions.saved)
        assertEquals(null, vm.message.value)
    }

    @Test
    fun `an unsaved edition cannot be removed and a failed removal is reported`() {
        val vm = viewModel(FakeCatalog(detail = detail))
        vm.requestRemove()
        assertEquals(false, vm.confirmingRemoval.value)

        status.value = ListStatus.LIBRARY
        actions.error = IllegalStateException("base de datos")
        vm.requestRemove()
        vm.confirmRemove()
        assertEquals(DetailMessage.REMOVE_FAILED, vm.message.value)
    }

    @Test
    fun `nothing is saved while the sheet is not loaded`() {
        val vm = viewModel(FakeCatalog(CatalogException.RateLimited(), detail))
        vm.addToLibrary()
        vm.addToWishlist()
        assertEquals(emptyList<String>(), actions.saved)
    }
}
