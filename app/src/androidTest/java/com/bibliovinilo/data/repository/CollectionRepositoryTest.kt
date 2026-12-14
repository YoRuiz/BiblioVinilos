package com.bibliovinilo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.CollectionList.LIBRARY
import com.bibliovinilo.data.db.CollectionList.WISHLIST
import com.bibliovinilo.data.db.TestData
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.ListStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** T-11: escenarios de RF-05, RF-06, RF-08 y RF-09 y reglas R-01…R-04. */
@RunWith(AndroidJUnit4::class)
class CollectionRepositoryTest {

    private class TestClock(var now: Long) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = Instant.ofEpochMilli(now)
    }

    private lateinit var db: BiblioDatabase
    private lateinit var clock: TestClock
    private lateinit var releases: ReleaseRepository
    private lateinit var collection: CollectionRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BiblioDatabase::class.java,
        ).build()
        clock = TestClock(now = 1_000L)
        releases = ReleaseRepository(db.releaseDao())
        collection = CollectionRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun saved(externalId: String, masterId: String? = null): String =
        releases.saveSnapshot(TestData.release(id = "ignored", externalId = externalId, masterId = masterId))

    // RF-05 · Escenario: Añadir edición nueva
    @Test
    fun rf05_addingANewReleaseStoresItAndShowsInYourLibrary() = runTest {
        val id = saved("1")

        assertEquals(AddToLibraryResult.Added, collection.addToLibrary(id))

        assertEquals(ListStatus.LIBRARY, collection.observeStatus(id).first())
        assertEquals(listOf(id), collection.observeList(LIBRARY).first().map { it.release.id })
        assertEquals(1_000L, collection.observeList(LIBRARY).first().single().item.addedAt)
    }

    // RF-05 · Escenario: La edición está en la Wishlist → RF-09
    @Test
    fun rf05_addingAReleaseFromTheWishlistMovesIt() = runTest {
        val id = saved("1")
        collection.addToWishlist(id)
        clock.now = 9_000L

        assertEquals(AddToLibraryResult.MovedFromWishlist, collection.addToLibrary(id))

        val item = collection.observeList(LIBRARY).first().single().item
        assertEquals(1_000L, item.addedAt)
        assertEquals(9_000L, item.movedToLibraryAt)
        assertEquals(0, collection.observeCount(WISHLIST).first())
    }

    // RF-05 · Escenario: La edición ya está en la Biblioteca (R-01)
    @Test
    fun rf05_addingAReleaseAlreadyInTheLibraryDoesNothing() = runTest {
        val id = saved("1")
        collection.addToLibrary(id)

        assertEquals(AddToLibraryResult.AlreadyInLibrary, collection.addToLibrary(id))
        assertEquals(1, collection.observeCount(LIBRARY).first())
    }

    // RF-06 · Añadir a la Wishlist
    @Test
    fun rf06_addingANewReleaseToTheWishlist() = runTest {
        val id = saved("1")

        assertEquals(AddToWishlistResult.Added, collection.addToWishlist(id))
        assertEquals(ListStatus.WISHLIST, collection.observeStatus(id).first())
    }

    // RF-06 · "Ya lo tienes" (R-03)
    @Test
    fun rf06_aReleaseYouOwnIsNotAddedToTheWishlist() = runTest {
        val id = saved("1")
        collection.addToLibrary(id)

        assertEquals(AddToWishlistResult.AlreadyOwned, collection.addToWishlist(id))
        assertEquals(0, collection.observeCount(WISHLIST).first())
        assertEquals(ListStatus.LIBRARY, collection.observeStatus(id).first())
    }

    // RF-06 · Ya en la Wishlist (R-01)
    @Test
    fun rf06_aReleaseAlreadyInTheWishlistIsNotAddedTwice() = runTest {
        val id = saved("1")
        collection.addToWishlist(id)

        assertEquals(AddToWishlistResult.AlreadyInWishlist, collection.addToWishlist(id))
        assertEquals(1, collection.observeCount(WISHLIST).first())
    }

    // R-04
    @Test
    fun r04_anotherEditionOfTheSameAlbumCanBeInTheWishlist() = runTest {
        val original = saved("1", masterId = "m1")
        val coloredReissue = saved("2", masterId = "m1")
        collection.addToLibrary(original)

        assertEquals(AddToWishlistResult.Added, collection.addToWishlist(coloredReissue))
        assertEquals(1, collection.observeCount(LIBRARY).first())
        assertEquals(1, collection.observeCount(WISHLIST).first())
    }

    // RF-09 · Escenario: Lo he comprado
    @Test
    fun rf09_iBoughtIt() = runTest {
        val id = saved("1")
        collection.addToWishlist(id)
        clock.now = 5_000L

        assertTrue(collection.moveToLibrary(id))

        assertEquals(0, collection.observeCount(WISHLIST).first())
        val item = collection.observeList(LIBRARY).first().single().item
        assertEquals(1_000L, item.addedAt)
        assertEquals(5_000L, item.movedToLibraryAt)
        assertFalse("Una segunda vez no hace nada", collection.moveToLibrary(id))
    }

    // RF-08 · Borrar con deshacer
    @Test
    fun rf08_removeAndUndoRestoresTheSameItem() = runTest {
        val id = saved("1")
        collection.addToWishlist(id)
        val before = collection.observeList(WISHLIST).first().single().item

        val removed = collection.remove(id)
        assertEquals(ListStatus.NONE, collection.observeStatus(id).first())

        collection.undoRemove(requireNotNull(removed))
        assertEquals(before, collection.observeList(WISHLIST).first().single().item)
    }

    // RF-08 · Borrar de una lista no afecta a la otra
    @Test
    fun rf08_removingFromOneListDoesNotTouchTheOther() = runTest {
        val a = saved("1")
        val b = saved("2")
        collection.addToLibrary(a)
        collection.addToWishlist(b)

        collection.remove(a)

        assertEquals(0, collection.observeCount(LIBRARY).first())
        assertEquals(1, collection.observeCount(WISHLIST).first())
        assertNull("Quitar algo que no está devuelve null", collection.remove(a))
    }

    // P-04 + RF-08: la instantánea sobrevive al deshacer y se limpia después
    @Test
    fun orphanSnapshotsArePurgedOnlyWhenNotInAnyList() = runTest {
        val kept = saved("1")
        val removed = saved("2")
        collection.addToLibrary(kept)
        collection.addToLibrary(removed)
        collection.remove(removed)

        val purged = releases.purgeOrphans()

        assertEquals(listOf(removed), purged.map { it.id })
        assertNull(releases.getById(removed))
        assertEquals(kept, releases.getById(kept)?.id)
    }

    // P-04: guardar dos veces la misma edición conserva la copia existente
    @Test
    fun savingTheSameCatalogEditionTwiceReusesTheLocalCopy() = runTest {
        val first = saved("249504")
        val second = saved("249504")
        val otherSource = releases.saveSnapshot(
            TestData.release(id = "x", externalId = "249504", source = CatalogSource.MUSICBRAINZ),
        )

        assertEquals(first, second)
        assertNotEquals(first, otherSource)
        assertNotEquals("ignored", first)
    }
}
