package com.bibliovinilo.ui.navigation

import androidx.lifecycle.ViewModel
import com.bibliovinilo.domain.DiscogsTokenStore
import com.bibliovinilo.domain.TokenStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Estado global que decide la navegación: si hay token de Discogs (RF-14). */
@HiltViewModel
class AppViewModel @Inject constructor(store: DiscogsTokenStore) : ViewModel() {
    val tokenStatus: StateFlow<TokenStatus> = store.status
}
