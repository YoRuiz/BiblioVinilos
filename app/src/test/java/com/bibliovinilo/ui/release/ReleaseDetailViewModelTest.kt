package com.bibliovinilo.ui.release

import androidx.lifecycle.SavedStateHandle
import com.bibliovinilo.domain.CollectionStatusReader
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.ui.search.SearchFailure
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

    private fun viewModel(catalog: CatalogProvider) =
        ReleaseDetailViewModel(SavedStateHandle(mapOf("externalId" to "9287809")), catalog, reader)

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
}
