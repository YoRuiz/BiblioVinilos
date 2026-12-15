package com.bibliovinilo.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.data.images.CoverStore
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.data.repository.CollectionService
import com.bibliovinilo.data.repository.ReleaseRepository
import com.bibliovinilo.data.db.TestData
import com.bibliovinilo.data.settings.FakeSettings
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.sort.CollectionSort
import com.bibliovinilo.domain.sort.CollectionView
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** T-42 / RF-09 «Lo tengo» desde la Wishlist, con Room en memoria. */
@RunWith(AndroidJUnit4::class)
class WishlistViewModelTest {

    private lateinit var db: BiblioDatabase
    private lateinit var collection: CollectionRepository
    private lateinit var releases: ReleaseRepository
    private lateinit var service: CollectionService
    private lateinit var dir: File

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BiblioDatabase::class.java).build()
        collection = CollectionRepository(db, Clock.fixed(Instant.ofEpochMilli(9_000L), ZoneOffset.UTC))
        releases = ReleaseRepository(db.releaseDao())
        dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "covers-vm-test")
        service = CollectionService(releases, collection, CoverStore(dir, OkHttpClient()), CatalogModule.provideJson(), Clock.systemUTC())
    }

    @After
    fun tearDown() {
        db.close()
        dir.deleteRecursively()
    }

    private val settings = FakeSettings()

    private fun viewModel() = WishlistViewModel(collection, service, CatalogModule.provideJson(), SavedStateHandle(), settings)

    private suspend fun CollectionViewModel.loaded(): CollectionState.Loaded =
        withTimeout(5_000) { state.filterIsInstance<CollectionState.Loaded>().first() }

    // RF-09 · Escenario: Lo he comprado
    @Test
    fun gotItMovesTheRecordFromTheWishlistToTheLibrary() = runBlocking {
        val id = releases.saveSnapshot(TestData.release(id = "x", externalId = "1"))
        collection.addToWishlist(id)
        val wishlist = viewModel()
        val item = wishlist.loaded().sections.single().items.single()

        wishlist.moveToLibrary(item)

        // Entonces desaparece de la Wishlist…
        assertEquals(CollectionState.Empty, withTimeout(5_000) { wishlist.state.first { it == CollectionState.Empty } })
        assertEquals(
            CollectionMessage.MovedToLibrary(item.title),
            withTimeout(5_000) { wishlist.message.filterNotNull().first() },
        )
        // …y aparece en la Biblioteca con la fecha de paso registrada (la de alta se conserva: T-11).
        val moved = collection.observeList(CollectionList.LIBRARY).first().single()
        assertEquals(id, moved.release.id)
        assertEquals(9_000L, moved.item.movedToLibraryAt)
    }

    // RF-08: confirmación antes de borrar y «Deshacer».
    @Test
    fun removingAsksFirstAndCanBeUndone() = runBlocking {
        val id = releases.saveSnapshot(TestData.release(id = "x", externalId = "1"))
        collection.addToWishlist(id)
        val wishlist = viewModel()
        val item = wishlist.loaded().sections.single().items.single()

        wishlist.requestRemove(item)
        assertEquals(item, wishlist.pendingRemoval.value)
        wishlist.cancelRemove()
        assertNull(wishlist.pendingRemoval.value)
        assertEquals(1, wishlist.loaded().total)

        wishlist.requestRemove(item)
        wishlist.confirmRemove()
        assertNull(wishlist.pendingRemoval.value)
        withTimeout(5_000) { wishlist.state.first { it == CollectionState.Empty } }
        val message = withTimeout(5_000) { wishlist.message.filterIsInstance<CollectionMessage.Removed>().first() }
        assertEquals(item.title, message.title)

        wishlist.undoRemove(message.removed)
        assertEquals(1, wishlist.loaded().total)
    }

    @Test
    fun aSecondGotItDoesNothing() = runBlocking {
        val id = releases.saveSnapshot(TestData.release(id = "x", externalId = "1"))
        collection.addToWishlist(id)
        val wishlist = viewModel()
        val item = wishlist.loaded().sections.single().items.single()
        collection.moveToLibrary(id) // p. ej. ya movido desde la ficha

        wishlist.moveToLibrary(item)

        withTimeout(5_000) { wishlist.state.first { it == CollectionState.Empty } }
        assertNull(wishlist.message.value)
        assertEquals(1, collection.observeList(CollectionList.LIBRARY).first().size)
    }

    // RF-13 · Escenarios: Orden por defecto y Vista por defecto
    @Test
    fun theListOpensWithTheDefaultsAndAChoiceHereDoesNotChangeThem() = runBlocking {
        settings.defaultSort.value = CollectionSort.TITLE
        settings.defaultView.value = CollectionView.LIST
        val id = releases.saveSnapshot(TestData.release(id = "x", externalId = "1"))
        collection.addToWishlist(id)
        val wishlist = viewModel()
        wishlist.loaded()
        assertEquals(CollectionSort.TITLE, wishlist.sort.value)
        assertEquals(CollectionView.LIST, wishlist.view.value)

        // Sin elegir nada en la lista, sigue al valor por defecto.
        settings.defaultSort.value = CollectionSort.YEAR_DESC
        withTimeout(5_000) { wishlist.sort.first { it == CollectionSort.YEAR_DESC } }

        // Elegido en la lista: manda en la lista, y Ajustes no cambia.
        wishlist.onViewChange(CollectionView.SHELF)
        settings.defaultView.value = CollectionView.LIST
        withTimeout(5_000) { wishlist.view.first { it == CollectionView.SHELF } }
        assertEquals(CollectionView.LIST, settings.defaultView.value)
    }
}
