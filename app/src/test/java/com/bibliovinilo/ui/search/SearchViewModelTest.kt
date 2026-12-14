package com.bibliovinilo.ui.search

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-32 / RF-03 y RF-02 (código sin resultados → búsqueda manual prellenada). */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val catalog = PagedFakeCatalog().apply { pages[1] = Result.success(listOf(edition("1"))) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `nothing is searched until the user asks`() {
        val vm = SearchViewModel(SavedStateHandle(), catalog)
        assertEquals(PagedState.Idle, vm.results.value)
        vm.submit()
        assertEquals(0, catalog.textCalls.size)
    }

    @Test
    fun `a prefilled code from the scanner is searched on opening`() {
        val vm = SearchViewModel(SavedStateHandle(mapOf("query" to "5099902987613")), catalog)
        assertEquals("5099902987613", vm.query.value)
        assertEquals(listOf(Triple("5099902987613", null, null)), catalog.textCalls)
        assertTrue(vm.results.value is PagedState.Loaded)
    }

    @Test
    fun `text and catalog number are trimmed and sent together`() {
        val vm = SearchViewModel(SavedStateHandle(), catalog)
        vm.onQueryChange("  pink floyd ")
        vm.onCatnoChange(" SHVL 804 ")
        vm.submit()
        assertEquals(Triple("pink floyd", "SHVL 804", null), catalog.textCalls.single())
    }

    @Test
    fun `catalog number alone is enough`() {
        val vm = SearchViewModel(SavedStateHandle(), catalog)
        vm.onCatnoChange("PFRLP8")
        assertTrue(vm.canSubmit)
        vm.submit()
        assertEquals(Triple("", "PFRLP8", null), catalog.textCalls.single())
    }

    @Test
    fun `work editions are loaded for the work of the route`() {
        val vm = WorkEditionsViewModel(
            SavedStateHandle(mapOf("workId" to "10362", "title" to "The Dark Side Of The Moon", "artist" to "Pink Floyd")),
            catalog,
        )
        assertEquals(listOf("10362" to null), catalog.workCalls)
        assertEquals("Pink Floyd", vm.artist)
        assertTrue(vm.editions.value is PagedState.Loaded)
    }
}
