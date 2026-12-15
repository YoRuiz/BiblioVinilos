package com.bibliovinilo.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** RF-13: el orden y la vista por defecto se guardan en el móvil y sobreviven a cerrar la app. */
class DataStoreSettingsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() = scopes.forEach { it.cancel() }

    /** Cada llamada es como abrir la app de nuevo: un DataStore nuevo sobre el mismo archivo. */
    private fun open() = CoroutineScope(Dispatchers.IO + SupervisorJob()).let { scope ->
        scopes.forEach { it.cancel() }
        scopes += scope
        PreferenceDataStoreFactory.create(scope = scope) { folder.root.resolve("settings.preferences_pb") }
    }

    @Test
    fun withoutChoicesTheListsOpenByArtistOnTheShelf() = runBlocking {
        val settings = DataStoreSettings(open())
        assertEquals(CollectionSort.ARTIST, settings.defaultSort.first())
        assertEquals(CollectionView.SHELF, settings.defaultView.first())
    }

    // RF-13 · Escenario: Orden por defecto (y la vista), también tras volver a abrir la app
    @Test
    fun theChoicesAreKeptAfterReopeningTheApp() = runBlocking {
        DataStoreSettings(open()).apply {
            setDefaultSort(CollectionSort.TITLE)
            setDefaultView(CollectionView.LIST)
        }
        val reopened = DataStoreSettings(open())
        assertEquals(CollectionSort.TITLE, reopened.defaultSort.first())
        assertEquals(CollectionView.LIST, reopened.defaultView.first())
    }

    @Test
    fun anUnknownStoredValueFallsBackToTheDefault() = runBlocking {
        open().edit { it[stringPreferencesKey("default_sort")] = "GENRE" }
        assertEquals(CollectionSort.ARTIST, DataStoreSettings(open()).defaultSort.first())
    }

    // RF-15 · Escenario: Compartir (el aviso solo la primera vez, también tras reabrir la app)
    @Test
    fun theShareNoticeIsRememberedOnceAccepted() = runBlocking {
        val settings = DataStoreSettings(open())
        assertEquals(false, settings.coverShareNoticeAccepted.first())
        settings.acceptCoverShareNotice()
        assertEquals(true, DataStoreSettings(open()).coverShareNoticeAccepted.first())
    }
}
