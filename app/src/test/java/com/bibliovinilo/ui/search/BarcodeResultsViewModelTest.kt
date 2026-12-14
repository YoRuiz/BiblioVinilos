package com.bibliovinilo.ui.search

import androidx.lifecycle.SavedStateHandle
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseFormat
import com.bibliovinilo.domain.catalog.ReleaseSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** T-31 / RF-02: estados de la búsqueda por código. */
@OptIn(ExperimentalCoroutinesApi::class)
class BarcodeResultsViewModelTest {

    private class FakeCatalog(var results: List<ReleaseSummary> = emptyList(), var error: CatalogException? = null) : CatalogProvider {
        val barcodes = mutableListOf<String>()
        override suspend fun searchByBarcode(code: String): List<ReleaseSummary> {
            barcodes += code
            error?.let { throw it }
            return results
        }
        override suspend fun searchByText(query: String, catno: String?, after: PageToken?) = CatalogPage.EMPTY
        override suspend fun getWorkEditions(workId: String, after: PageToken?) = CatalogPage.EMPTY
        override suspend fun getRelease(externalId: String): ReleaseDetail = throw CatalogException.NotFound()
    }

    private fun edition(id: String, country: String) = ReleaseSummary(
        CatalogSourceId.DISCOGS, id, null, "Pink Floyd", "The Dark Side Of The Moon", 2016, country,
        "Pink Floyd Records", "PFRLP8", listOf(ReleaseFormat("Vinyl", 1, "180g", listOf("LP"))), "https://img/$id.jpg", null,
    )

    private val code = "5099902987613"

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(catalog: CatalogProvider) =
        BarcodeResultsViewModel(SavedStateHandle(mapOf("barcode" to code)), catalog)

    @Test
    fun `three editions show the selector`() {
        val catalog = FakeCatalog(listOf(edition("1", "UK"), edition("2", "Europe"), edition("3", "US")))
        val state = viewModel(catalog).state.value as BarcodeSearchState.Multiple
        assertEquals(listOf("1", "2", "3"), state.candidates.map { it.externalId })
        assertEquals(listOf(code), catalog.barcodes)
    }

    @Test
    fun `a single edition opens its detail`() {
        val state = viewModel(FakeCatalog(listOf(edition("9287809", "UK")))).state.value
        assertEquals("9287809", (state as BarcodeSearchState.Single).candidate.externalId)
    }

    @Test
    fun `no editions offers the manual search`() {
        assertEquals(BarcodeSearchState.Empty, viewModel(FakeCatalog()).state.value)
    }

    @Test
    fun `failures are explained and can be retried`() {
        val catalog = FakeCatalog(error = CatalogException.Network(java.io.IOException("sin red")))
        val vm = viewModel(catalog)
        assertEquals(BarcodeSearchState.Failed(SearchFailure.OFFLINE), vm.state.value)

        catalog.error = null
        catalog.results = listOf(edition("1", "UK"), edition("2", "US"))
        vm.retry()
        assertEquals(2, (vm.state.value as BarcodeSearchState.Multiple).candidates.size)
        assertEquals(2, catalog.barcodes.size)
    }

    @Test
    fun `every catalog error has its message`() {
        val cases = mapOf(
            CatalogException.RateLimited() to SearchFailure.BUSY,
            CatalogException.Unauthorized() to SearchFailure.UNAUTHORIZED,
            CatalogException.Server(502) to SearchFailure.UNAVAILABLE,
            CatalogException.InvalidResponse(RuntimeException()) to SearchFailure.UNAVAILABLE,
        )
        for ((error, failure) in cases) {
            assertEquals(BarcodeSearchState.Failed(failure), viewModel(FakeCatalog(error = error)).state.value)
        }
    }
}
