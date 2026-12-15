package com.bibliovinilo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bibliovinilo.domain.DiscogsTokenStore
import com.bibliovinilo.domain.TokenStatus
import com.bibliovinilo.domain.settings.AppSettings
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que muestra Ajustes (RF-13); `null` mientras se leen los ajustes guardados. */
data class SettingsState(val sort: CollectionSort, val view: CollectionView, val token: TokenStatus)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: AppSettings,
    tokens: DiscogsTokenStore,
) : ViewModel() {

    val state: StateFlow<SettingsState?> =
        combine(settings.defaultSort, settings.defaultView, tokens.status, ::SettingsState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onSortChange(sort: CollectionSort) {
        viewModelScope.launch { settings.setDefaultSort(sort) }
    }

    fun onViewChange(view: CollectionView) {
        viewModelScope.launch { settings.setDefaultView(view) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
