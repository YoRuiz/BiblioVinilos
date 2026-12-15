package com.bibliovinilo.data.auth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.TokenStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore

/** T-15 / RF-14: el token se guarda cifrado con el Keystore y se recuerda entre arranques. */
@RunWith(AndroidJUnit4::class)
class EncryptedTokenStoreTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("discogs_auth_test", Context.MODE_PRIVATE)
    private val alias = "discogs_token_test"
    private val token = "test-token-not-real-123"

    private fun store() = EncryptedTokenStore(prefs, KeystoreTokenCipher(alias))

    @Before
    fun setUp() = clean()

    @After
    fun tearDown() = clean()

    private fun clean() {
        prefs.edit().clear().commit()
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)
    }

    @Test
    fun firstUseHasNoToken() {
        assertEquals(TokenStatus.MISSING, store().status.value)
        assertNull(store().current())
    }

    // RF-14 · «la próxima vez que abra la app no se me vuelve a pedir»
    @Test
    fun aSavedTokenIsRememberedAndStoredEncrypted() = runBlocking {
        store().save(token)

        val reopened = store()
        assertEquals(TokenStatus.VALID, reopened.status.value)
        assertEquals(token, reopened.current())
        assertFalse("En disco no está en claro", prefs.all.values.joinToString().contains(token))
        assertFalse(reopened.toString().contains(token))
    }

    // RF-14 · Escenario: Discogs rechaza el token guardado
    @Test
    fun aRejectedTokenStaysRejectedUntilANewOneIsSaved() = runBlocking {
        val store = store()
        store.save(token)
        store.markRejected("otro-token")
        assertEquals("Una respuesta con otro token no cuenta", TokenStatus.VALID, store.status.value)

        store.markRejected(token)
        assertEquals(TokenStatus.REJECTED, store.status.value)
        assertEquals(TokenStatus.REJECTED, store().status.value)

        store.save("token-nuevo")
        assertEquals(TokenStatus.VALID, store.status.value)
        assertEquals("token-nuevo", store().current())
    }

    @Test
    fun aTokenThatCannotBeDecryptedIsAskedAgain() = runBlocking {
        store().save(token)
        // Como al restaurar una copia en otro móvil: la clave del Keystore no está.
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)

        val reopened = store()
        assertEquals(TokenStatus.MISSING, reopened.status.value)
        assertNull(reopened.current())
    }
}
