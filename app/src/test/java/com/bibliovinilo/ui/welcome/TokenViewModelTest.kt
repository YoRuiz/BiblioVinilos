package com.bibliovinilo.ui.welcome

import com.bibliovinilo.data.auth.TokenCheck
import com.bibliovinilo.domain.DiscogsTokenStore
import com.bibliovinilo.domain.TokenStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-33 / RF-14: el token solo se guarda si Discogs lo acepta. */
class TokenViewModelTest {

    private class FakeStore : DiscogsTokenStore {
        val saved = mutableListOf<String>()
        override val status: StateFlow<TokenStatus> = MutableStateFlow(TokenStatus.MISSING)
        override fun current(): String? = saved.lastOrNull()
        override suspend fun save(token: String) {
            saved += token
        }
        override fun markRejected(token: String) = Unit
    }

    private val store = FakeStore()
    private val checked = mutableListOf<String>()

    private fun viewModel(result: TokenCheck, initial: String = "") =
        TokenViewModel(store, { token -> checked += token; result }, initial)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    // RF-14 · Escenario: Primer uso con un token válido
    @Test
    fun `a valid token is saved and the screen can close`() {
        val vm = viewModel(TokenCheck.VALID)
        vm.onTokenChange("  abc123 ")
        vm.submit()
        assertEquals(listOf("abc123"), checked)
        assertEquals(listOf("abc123"), store.saved)
        assertTrue(vm.state.value.saved)
        assertNull(vm.state.value.error)
    }

    // RF-14 · Escenario: Token incorrecto
    @Test
    fun `an invalid token is not saved and says why`() {
        val vm = viewModel(TokenCheck.INVALID)
        vm.onTokenChange("malo")
        vm.submit()
        assertTrue(store.saved.isEmpty())
        assertFalse(vm.state.value.saved)
        assertEquals(TokenCheck.INVALID, vm.state.value.error)
        assertFalse(vm.state.value.checking)

        vm.onTokenChange("malo2")
        assertNull("Al corregirlo desaparece el aviso", vm.state.value.error)
    }

    // RF-14 · Escenario: Sin conexión en el primer uso
    @Test
    fun `without a connection nothing is saved`() {
        val vm = viewModel(TokenCheck.NO_CONNECTION)
        vm.onTokenChange("abc123")
        vm.submit()
        assertTrue(store.saved.isEmpty())
        assertEquals(TokenCheck.NO_CONNECTION, vm.state.value.error)
    }

    @Test
    fun `an empty field is not sent to Discogs`() {
        val vm = viewModel(TokenCheck.VALID)
        vm.submit()
        assertTrue(checked.isEmpty())
        assertEquals(TokenCheck.INVALID, vm.state.value.error)
    }

    @Test
    fun `the development token can come prefilled`() {
        assertEquals("dev", viewModel(TokenCheck.VALID, initial = "dev").state.value.token)
    }
}
