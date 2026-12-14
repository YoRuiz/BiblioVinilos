package com.bibliovinilo.ui.search

import com.bibliovinilo.domain.catalog.CatalogException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** T-32 / RF-03: paginación con «Cargar más» y degradación por página (P-03). */
@OptIn(ExperimentalCoroutinesApi::class)
class PagedLoaderTest {

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val catalog = PagedFakeCatalog()
    private val loader = PagedLoader(scope)

    private fun start() = loader.start { after -> catalog.searchByText("pink floyd", null, after) }

    @Test
    fun `first page loads with total and more pages`() {
        catalog.pages[1] = Result.success(listOf(edition("1"), edition("2")))
        catalog.totalPages = 2
        catalog.total = 1017
        start()
        val state = loader.state.value as PagedState.Loaded
        assertEquals(listOf("1", "2"), state.items.map { it.externalId })
        assertEquals(1017, state.totalItems)
        assertTrue(state.hasMore)
    }

    @Test
    fun `load more appends without repeating editions`() {
        catalog.pages[1] = Result.success(listOf(edition("1"), edition("2")))
        catalog.pages[2] = Result.success(listOf(edition("2"), edition("3")))
        catalog.totalPages = 2
        start()
        loader.loadMore()
        val state = loader.state.value as PagedState.Loaded
        assertEquals(listOf("1", "2", "3"), state.items.map { it.externalId })
        assertFalse(state.hasMore)
    }

    @Test
    fun `a failing page keeps what was loaded and can be retried`() {
        catalog.pages[1] = Result.success(listOf(edition("1")))
        catalog.pages[2] = Result.failure(CatalogException.Network(IOException()))
        catalog.totalPages = 2
        start()
        loader.loadMore()
        val failed = loader.state.value as PagedState.Loaded
        assertEquals(SearchFailure.OFFLINE, failed.loadMoreFailed)
        assertEquals(1, failed.items.size)

        catalog.pages[2] = Result.success(listOf(edition("2")))
        loader.loadMore()
        assertEquals(listOf("1", "2"), (loader.state.value as PagedState.Loaded).items.map { it.externalId })
    }

    @Test
    fun `nothing found is empty and a failure can be retried`() {
        start()
        assertEquals(PagedState.Empty, loader.state.value)

        catalog.pages[1] = Result.failure(CatalogException.RateLimited())
        start()
        assertEquals(PagedState.Failed(SearchFailure.BUSY), loader.state.value)
        catalog.pages[1] = Result.success(listOf(edition("1")))
        loader.retry()
        assertTrue(loader.state.value is PagedState.Loaded)
    }

    @Test
    fun `empty first pages with more behind are skipped`() {
        // Como en MusicBrainz: la primera página de un release group puede no tener vinilos.
        catalog.pages[2] = Result.success(listOf(edition("mb-vinyl")))
        catalog.totalPages = 3
        start()
        val state = loader.state.value as PagedState.Loaded
        assertEquals(listOf("mb-vinyl"), state.items.map { it.externalId })
        assertTrue(state.hasMore)
    }
}
