package com.bibliovinilo.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.data.repository.ReleaseRepository
import com.bibliovinilo.data.db.TestData
import com.bibliovinilo.di.CatalogModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** T-42 / RF-09 «Lo tengo» desde la Wishlist, con Room en memoria. */
@RunWith(AndroidJUnit4::class)
class WishlistViewModelTest {

    private lateinit var db: BiblioDatabase
    private lateinit var collection: CollectionRepository
    private lateinit var releases: ReleaseRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BiblioDatabase::class.java).build()
        collection = CollectionRepository(db, Clock.fixed(Instant.ofEpochMilli(9_000L), ZoneOffset.UTC))
        releases = ReleaseRepository(db.releaseDao())
    }

    @After
    fun tearDown() = db.close()

    private fun viewModel() = WishlistViewModel(collection, CatalogModule.provideJson(), SavedStateHandle())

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
}
