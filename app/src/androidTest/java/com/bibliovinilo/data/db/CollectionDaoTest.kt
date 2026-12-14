package com.bibliovinilo.data.db

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.data.db.CollectionList.LIBRARY
import com.bibliovinilo.data.db.CollectionList.WISHLIST
import com.bibliovinilo.data.db.TestData.item
import com.bibliovinilo.data.db.TestData.release
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** T-10: restricciones de BD que sostienen R-01…R-04, RF-08 y RF-09. */
@RunWith(AndroidJUnit4::class)
class CollectionDaoTest {

    private lateinit var db: BiblioDatabase
    private lateinit var releases: ReleaseDao
    private lateinit var collection: CollectionDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BiblioDatabase::class.java,
        ).build()
        releases = db.releaseDao()
        collection = db.collectionDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun addedReleaseAppearsInItsListWithItsSnapshot() = runTest {
        releases.insert(release("r1", title = "Abbey Road"))
        collection.insert(item("i1", "r1", LIBRARY))

        val library = collection.observeList(LIBRARY).first()
        assertEquals(listOf("Abbey Road"), library.map { it.release.title })
        assertEquals(emptyList<CollectionEntry>(), collection.observeList(WISHLIST).first())
        assertEquals(1, collection.observeCount(LIBRARY).first())
    }

    @Test
    fun r01_sameReleaseCannotBeAddedTwiceToTheSameList() = runTest {
        releases.insert(release("r1"))
        collection.insert(item("i1", "r1", LIBRARY))

        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { collection.insert(item("i2", "r1", LIBRARY)) }
        }
    }

    @Test
    fun r03_sameReleaseCannotBeInBothLists() = runTest {
        releases.insert(release("r1"))
        collection.insert(item("i1", "r1", WISHLIST))

        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { collection.insert(item("i2", "r1", LIBRARY)) }
        }
    }

    @Test
    fun r04_differentEditionsOfTheSameAlbumAreIndependent() = runTest {
        releases.insert(release("original", masterId = "m1"))
        releases.insert(release("reissue", masterId = "m1"))
        collection.insert(item("i1", "original", LIBRARY))
        collection.insert(item("i2", "reissue", WISHLIST))

        assertEquals(listOf("original"), collection.observeList(LIBRARY).first().map { it.release.id })
        assertEquals(listOf("reissue"), collection.observeList(WISHLIST).first().map { it.release.id })
    }

    @Test
    fun sameCatalogEditionIsStoredOnlyOnce() = runTest {
        releases.insert(release("r1", externalId = "249504"))

        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { releases.insert(release("r2", externalId = "249504")) }
        }
        // Misma id externa en otra fuente sí es otra edición.
        releases.insert(release("r3", externalId = "249504", source = CatalogSource.MUSICBRAINZ))
        assertEquals("r1", releases.findByExternalId(CatalogSource.DISCOGS, "249504")?.id)
    }

    @Test
    fun itemRequiresAnExistingRelease() = runTest {
        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { collection.insert(item("i1", "missing", LIBRARY)) }
        }
    }

    @Test
    fun rf09_movingFromWishlistKeepsAddedDateAndRecordsTheMove() = runTest {
        releases.insert(release("r1"))
        collection.insert(item("i1", "r1", WISHLIST, addedAt = 2_000L))

        val moved = collection.moveWishlistToLibrary("r1", movedAt = 5_000L)

        assertEquals(1, moved)
        val stored = collection.getByReleaseId("r1")
        assertEquals(LIBRARY, stored?.list)
        assertEquals(2_000L, stored?.addedAt)
        assertEquals(5_000L, stored?.movedToLibraryAt)
        assertEquals(emptyList<CollectionEntry>(), collection.observeList(WISHLIST).first())
    }

    @Test
    fun rf09_moveDoesNothingIfTheReleaseIsNotInTheWishlist() = runTest {
        releases.insert(release("r1"))
        collection.insert(item("i1", "r1", LIBRARY))

        assertEquals(0, collection.moveWishlistToLibrary("r1", movedAt = 5_000L))
        assertNull(collection.getByReleaseId("r1")?.movedToLibraryAt)
    }

    @Test
    fun rf08_deletingFromOneListDoesNotAffectTheOther() = runTest {
        releases.insert(release("a"))
        releases.insert(release("b"))
        val inLibrary = item("i1", "a", LIBRARY)
        collection.insert(inLibrary)
        collection.insert(item("i2", "b", WISHLIST))

        collection.delete(inLibrary)

        assertEquals(0, collection.observeCount(LIBRARY).first())
        assertEquals(1, collection.observeCount(WISHLIST).first())
        // La instantánea queda huérfana hasta que el repositorio decida limpiarla (T-11, deshacer).
        assertEquals(listOf("a"), releases.getOrphans().map { it.id })
    }

    @Test
    fun listStatusIsObservableForTheReleaseDetail() = runTest {
        releases.insert(release("r1"))
        assertNull(collection.observeByReleaseId("r1").first())
        collection.insert(item("i1", "r1", WISHLIST))
        assertEquals(WISHLIST, collection.observeByReleaseId("r1").first()?.list)
    }

    // T-40 · RF-04: la ficha llega desde el catálogo (fuente + id externo), no con el id interno.
    @Test
    fun listStatusIsFoundFromTheCatalogEdition() = runTest {
        val saved = release("r1")
        releases.insert(saved)
        assertNull(collection.observeByExternalId(saved.source, saved.externalId).first())
        collection.insert(item("i1", "r1", LIBRARY))
        assertEquals(LIBRARY, collection.observeByExternalId(saved.source, saved.externalId).first()?.list)
        val other = if (saved.source == CatalogSource.DISCOGS) CatalogSource.MUSICBRAINZ else CatalogSource.DISCOGS
        assertNull(collection.observeByExternalId(other, saved.externalId).first())
    }
}
