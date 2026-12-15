package com.bibliovinilo.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliovinilo.data.catalog.discogs.DiscogsMapper
import com.bibliovinilo.data.catalog.discogs.DiscogsRelease
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.images.CoverStore
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.AddToLibraryResult
import com.bibliovinilo.domain.AddToWishlistResult
import com.bibliovinilo.domain.ListStatus
import com.bibliovinilo.domain.catalog.ReleaseDetail
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock

/** T-41: escenarios de RF-05 y RF-06 con la base de datos real y portadas guardadas (RNF-10). */
@RunWith(AndroidJUnit4::class)
class CollectionServiceTest {

    private val json = CatalogModule.provideJson()
    private val coverBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 42, 0xFF.toByte(), 0xD9.toByte())

    /** Servidor de imágenes simulado: responde la portada o falla, y cuenta las descargas. */
    private var imagesAvailable = true
    private var downloads = 0

    private lateinit var db: BiblioDatabase
    private lateinit var dir: File
    private lateinit var releases: ReleaseRepository
    private lateinit var collection: CollectionRepository
    private lateinit var service: CollectionService

    private val detail: ReleaseDetail by lazy {
        val raw = InstrumentationRegistry.getInstrumentation().context.assets
            .open("release_9287809.json").bufferedReader().use { it.readText() }
        DiscogsMapper.toDetail(json.decodeFromString(DiscogsRelease.serializer(), raw), raw)
    }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, BiblioDatabase::class.java).build()
        dir = File(context.cacheDir, "covers-test").apply { deleteRecursively() }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            downloads++
            val builder = Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("")
            if (imagesAvailable) {
                builder.code(200).body(coverBytes.toResponseBody("image/jpeg".toMediaType())).build()
            } else {
                builder.code(503).body(ByteArray(0).toResponseBody(null)).build()
            }
        }.build()
        val clock = Clock.systemUTC()
        releases = ReleaseRepository(db.releaseDao())
        collection = CollectionRepository(db, clock)
        service = CollectionService(releases, collection, CoverStore(dir, client), json, clock)
    }

    @After
    fun tearDown() {
        db.close()
        dir.deleteRecursively()
    }

    private suspend fun saved() = releases.findByExternalId(CatalogSource.DISCOGS, "9287809")

    private suspend fun status() = collection.observeStatus(detail.source, detail.externalId).first()

    // RF-05 · Escenario: Añadir edición nueva
    @Test
    fun aNewEditionIsSavedWithItsDataAndCover() = runTest {
        assertEquals(AddToLibraryResult.Added, service.addToLibrary(detail))

        val snapshot = assertNotNullAndGet(saved())
        assertEquals("The Dark Side Of The Moon", snapshot.title)
        assertNotNull(snapshot.tracklistJson)
        assertEquals(detail.rawJson, snapshot.rawJson)
        val cover = File(assertNotNullAndGet(snapshot.coverLocalPath))
        assertArrayEquals(coverBytes, cover.readBytes())
        assertEquals(ListStatus.LIBRARY, status())
    }

    // RF-05 · Escenario: La edición está en la Wishlist
    @Test
    fun aWishlistEditionMovesToTheLibraryWithoutDownloadingAgain() = runTest {
        assertEquals(AddToWishlistResult.Added, service.addToWishlist(detail))
        assertEquals(ListStatus.WISHLIST, status())

        assertEquals(AddToLibraryResult.MovedFromWishlist, service.addToLibrary(detail))

        assertEquals(ListStatus.LIBRARY, status())
        assertEquals(1, downloads)
    }

    // RF-05 · Escenario: La edición ya está en la Biblioteca (R-01)
    @Test
    fun anEditionAlreadyInTheLibraryIsNotAddedTwice() = runTest {
        service.addToLibrary(detail)
        assertEquals(AddToLibraryResult.AlreadyInLibrary, service.addToLibrary(detail))
        assertEquals(1, collection.observeCount(com.bibliovinilo.data.db.CollectionList.LIBRARY).first())
    }

    // RF-06 · «Ya lo tienes» (R-03)
    @Test
    fun anOwnedEditionIsNotAddedToTheWishlist() = runTest {
        service.addToLibrary(detail)
        assertEquals(AddToWishlistResult.AlreadyOwned, service.addToWishlist(detail))
        assertEquals(ListStatus.LIBRARY, status())
    }

    // P-03: sin portada descargable la edición se guarda igual; se reintenta en el siguiente alta.
    @Test
    fun withoutTheCoverTheEditionIsStillSavedAndTheCoverIsRetriedLater() = runTest {
        imagesAvailable = false
        assertEquals(AddToWishlistResult.Added, service.addToWishlist(detail))
        assertNull(saved()?.coverLocalPath)

        imagesAvailable = true
        service.addToLibrary(detail)
        assertNotNull(saved()?.coverLocalPath)
    }

    // ADR-005: la portada se borra cuando la edición deja de estar en las listas.
    @Test
    fun removedEditionsLoseTheirCover() = runTest {
        service.addToLibrary(detail)
        val snapshot = assertNotNullAndGet(saved())
        val cover = File(assertNotNullAndGet(snapshot.coverLocalPath))

        collection.remove(snapshot.id)
        assertEquals(1, service.purgeOrphans())

        assertFalse(cover.exists())
        assertNull(saved())
        assertTrue(dir.list().orEmpty().isEmpty())
    }

    // RF-08 · borrar con «Deshacer»: hasta que pasa el plazo, la edición y su portada se conservan.
    @Test
    fun undoingARemovalRestoresTheSameListDatesAndCover() = runTest {
        service.addToWishlist(detail)
        val before = collection.observeList(com.bibliovinilo.data.db.CollectionList.WISHLIST).first().single().item
        val cover = File(assertNotNullAndGet(saved()?.coverLocalPath))

        val removed = assertNotNullAndGet(service.remove(before.releaseId))
        assertEquals(ListStatus.NONE, status())
        assertTrue("La portada espera al «Deshacer»", cover.exists())

        service.undoRemove(removed)

        assertEquals(ListStatus.WISHLIST, status())
        assertEquals(before, collection.observeList(com.bibliovinilo.data.db.CollectionList.WISHLIST).first().single().item)
        assertTrue(cover.exists())
    }

    // RF-08 + ADR-005: pasado el plazo, se borran la instantánea y la portada.
    @Test
    fun committingARemovalDeletesTheSnapshotAndCover() = runTest {
        service.addToLibrary(detail)
        val id = assertNotNullAndGet(saved()).id
        val cover = File(assertNotNullAndGet(saved()?.coverLocalPath))

        service.remove(id)
        service.commitRemoval(id)

        assertNull(saved())
        assertFalse(cover.exists())
    }

    // Dos borrados seguidos: confirmar el primero no puede purgar el segundo, que aún se puede deshacer.
    @Test
    fun aPendingUndoIsNotPurgedByAnotherRemoval() = runTest {
        val other = detail.copy(externalId = "1")
        service.addToLibrary(detail)
        service.addToWishlist(other)
        val first = assertNotNullAndGet(saved()).id
        val second = assertNotNullAndGet(releases.findByExternalId(CatalogSource.DISCOGS, "1")).id

        service.remove(first)
        val removedSecond = assertNotNullAndGet(service.remove(second))
        service.commitRemoval(first)

        assertNotNull("El segundo sigue a la espera", releases.findByExternalId(CatalogSource.DISCOGS, "1"))
        service.undoRemove(removedSecond)
        assertEquals(ListStatus.WISHLIST, collection.observeStatus(other.source, other.externalId).first())
        assertNull("El primero ya se ha purgado", saved())
    }

    // RF-08: borrar de una lista no afecta a la otra.
    @Test
    fun removingFromOneListLeavesTheOtherAlone() = runTest {
        val other = detail.copy(externalId = "1")
        service.addToLibrary(detail)
        service.addToWishlist(other)

        service.remove(assertNotNullAndGet(saved()).id)?.let { service.commitRemoval(it.releaseId) }

        assertEquals(0, collection.observeCount(com.bibliovinilo.data.db.CollectionList.LIBRARY).first())
        assertEquals(ListStatus.WISHLIST, collection.observeStatus(other.source, other.externalId).first())
    }

    // RF-08 · Borrar desde la ficha: por edición del catálogo, con «Deshacer» y borrado definitivo.
    @Test
    fun removingFromTheSheetCanBeUndoneOrMadeFinal() = runTest {
        service.addToWishlist(detail)
        val cover = File(assertNotNullAndGet(saved()?.coverLocalPath))

        val removed = assertNotNullAndGet(service.remove(detail.source, detail.externalId))
        assertEquals(ListStatus.WISHLIST, removed.from)
        assertEquals(ListStatus.NONE, status())
        assertTrue("La portada espera al «Deshacer»", cover.exists())
        service.undoRemove(removed)
        assertEquals(ListStatus.WISHLIST, status())

        val again = assertNotNullAndGet(service.remove(detail.source, detail.externalId))
        service.commitRemoval(again)
        assertNull(saved())
        assertFalse(cover.exists())
        assertNull("Ya no está en ninguna lista", service.remove(detail.source, detail.externalId))
    }

    private fun <T> assertNotNullAndGet(value: T?): T {
        assertNotNull(value)
        return requireNotNull(value)
    }
}
