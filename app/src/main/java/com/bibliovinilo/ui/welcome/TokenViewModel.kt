package com.bibliovinilo.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.auth.DiscogsTokenValidator
import com.bibliovinilo.data.auth.TokenCheck
import com.bibliovinilo.domain.DiscogsTokenStore
import com.bibliovinilo.domain.TokenStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que muestra la pantalla del token (RF-14). */
data class TokenFormState(
    val token: String = "",
    val checking: Boolean = false,
    /** Resultado de la última comprobación fallida; `null` si no hay error que mostrar. */
    val error: TokenCheck? = null,
    /** El token se ha comprobado y guardado: se puede salir de la pantalla. */
    val saved: Boolean = false,
)

/**
 * T-33: comprueba el token con Discogs y solo lo guarda si es válido (RF-14, ADR-006).
 * Nunca registra el token; la pantalla lo muestra oculto salvo que se pida verlo.
 */
@HiltViewModel
class TokenViewModel(
    private val store: DiscogsTokenStore,
    private val check: suspend (String) -> TokenCheck,
    initialToken: String,
) : ViewModel() {

    @Inject
    constructor(store: DiscogsTokenStore, validator: DiscogsTokenValidator) : this(
        store,
        validator::check,
        // Solo en depuración, y solo en el primer uso: nunca en la versión que se reparte.
        initialToken = if (store.status.value == TokenStatus.MISSING) BuildConfig.DEV_DISCOGS_TOKEN else "",
    )

    private val _state = MutableStateFlow(TokenFormState(token = initialToken))
    val state: StateFlow<TokenFormState> = _state.asStateFlow()

    fun onTokenChange(value: String) {
        _state.update { it.copy(token = value, error = null) }
    }

    fun submit() {
        val token = _state.value.token.trim()
        if (_state.value.checking) return
        if (token.isEmpty()) {
            _state.update { it.copy(error = TokenCheck.INVALID) }
            return
        }
        _state.update { it.copy(checking = true, error = null) }
        viewModelScope.launch {
            val result = check(token)
            if (result == TokenCheck.VALID) {
                store.save(token)
                _state.update { it.copy(checking = false, saved = true) }
            } else {
                _state.update { it.copy(checking = false, error = result) }
            }
        }
    }
}
