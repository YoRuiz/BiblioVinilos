package com.bibliovinilo.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bibliovinilo.domain.settings.AppSettings
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Ajustes en DataStore, no en la base de datos (plan técnico §5, ADR-002). Se guarda el nombre del valor. */
@Singleton
class DataStoreSettings @Inject constructor(private val store: DataStore<Preferences>) : AppSettings {

    override val defaultSort: Flow<CollectionSort> =
        store.data.map { it[SORT].toEnum(CollectionSort.ARTIST) }.distinctUntilChanged()

    override val defaultView: Flow<CollectionView> =
        store.data.map { it[VIEW].toEnum(CollectionView.SHELF) }.distinctUntilChanged()

    override val coverShareNoticeAccepted: Flow<Boolean> =
        store.data.map { it[SHARE_NOTICE] == true }.distinctUntilChanged()

    override suspend fun acceptCoverShareNotice() {
        store.edit { it[SHARE_NOTICE] = true }
    }

    override suspend fun setDefaultSort(sort: CollectionSort) {
        store.edit { it[SORT] = sort.name }
    }

    override suspend fun setDefaultView(view: CollectionView) {
        store.edit { it[VIEW] = view.name }
    }

    private companion object {
        val SORT = stringPreferencesKey("default_sort")
        val VIEW = stringPreferencesKey("default_view")
        val SHARE_NOTICE = booleanPreferencesKey("cover_share_notice_accepted")
    }
}

/** Un valor guardado que ya no existe (p. ej. tras una actualización) vuelve al de siempre. */
private inline fun <reified E : Enum<E>> String?.toEnum(fallback: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: fallback
