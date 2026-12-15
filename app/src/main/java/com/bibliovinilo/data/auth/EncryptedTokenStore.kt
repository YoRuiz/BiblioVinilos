package com.bibliovinilo.data.auth

import android.content.SharedPreferences
import android.util.Base64
import android.util.Log
import com.bibliovinilo.domain.DiscogsTokenStore
import com.bibliovinilo.domain.TokenStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * T-15: el token de Discogs, cifrado con [cipher], en unas preferencias propias (RF-14, ADR-006).
 * Se descifra una vez al crearse y queda en memoria para el interceptor.
 */
class EncryptedTokenStore(
    private val prefs: SharedPreferences,
    private val cipher: TokenCipher,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : DiscogsTokenStore {

    @Volatile
    private var token: String? = load()

    private val _status = MutableStateFlow(
        when {
            token == null -> TokenStatus.MISSING
            prefs.getBoolean(KEY_REJECTED, false) -> TokenStatus.REJECTED
            else -> TokenStatus.VALID
        },
    )
    override val status: StateFlow<TokenStatus> = _status.asStateFlow()

    override fun current(): String? = token

    override suspend fun save(token: String) {
        val clean = token.trim()
        require(clean.isNotEmpty()) { "Token vacío" }
        val encrypted = withContext(io) { cipher.encrypt(clean.toByteArray(Charsets.UTF_8)) }
        withContext(io) {
            prefs.edit()
                .putString(KEY_TOKEN, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putBoolean(KEY_REJECTED, false)
                .commit()
        }
        this.token = clean
        _status.value = TokenStatus.VALID
    }

    override fun markRejected(token: String) {
        // Solo si es el guardado: una respuesta tardía con un token ya sustituido no cuenta.
        if (token != this.token) return
        prefs.edit().putBoolean(KEY_REJECTED, true).apply()
        _status.value = TokenStatus.REJECTED
    }

    private fun load(): String? {
        val stored = prefs.getString(KEY_TOKEN, null) ?: return null
        return try {
            String(cipher.decrypt(Base64.decode(stored, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            // Otra instalación o copia restaurada: la clave no está. Se pide de nuevo (sin registrar el token).
            Log.w(TAG, "No se ha podido descifrar el token guardado: ${e.javaClass.simpleName}")
            prefs.edit().remove(KEY_TOKEN).remove(KEY_REJECTED).apply()
            null
        }
    }

    // El token no debe acabar en logs ni en mensajes de error.
    override fun toString(): String = "EncryptedTokenStore(status=${_status.value})"

    companion object {
        const val PREFS_NAME = "discogs_auth"
        private const val KEY_TOKEN = "token"
        private const val KEY_REJECTED = "rejected"
        private const val TAG = "EncryptedTokenStore"
    }
}
