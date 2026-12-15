package com.bibliovinilo.ui.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.data.db.BiblioDatabase
import com.bibliovinilo.data.db.TestData
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.data.repository.ReleaseRepository
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.VinylFinish
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock

/** T-61 / RF-10: el visor lee el disco guardado del móvil, sin catálogo ni red. */
@RunWith(AndroidJUnit4::class)
class VinylViewerViewModelTest {

    private lateinit var db: BiblioDatabase
    private lateinit var collection: CollectionRepository
    private lateinit var releases: ReleaseRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BiblioDatabase::class.java).build()
        collection = CollectionRepository(db, Clock.systemUTC())
        releases = ReleaseRepository(db.releaseDao())
    }

    @After
    fun tearDown() = db.close()

    private fun viewModel(externalId: String, supports3d: Boolean = true) = VinylViewerViewModel(
        SavedStateHandle(mapOf("source" to "DISCOGS", "externalId" to externalId)),
        collection,
        ViewerSupport { supports3d },
        CatalogModule.provideJson(),
    )

    private suspend fun VinylViewerViewModel.settled(): ViewerState =
        withTimeout(5_000) { state.first { it != ViewerState.Loading } }

    // RF-10 · Escenario: Sin conexión (todo sale de Room y de la portada guardada)
    @Test
    fun aSavedRecordIsShownWithItsCoverAndColor() = runBlocking {
        val id = releases.saveSnapshot(
            TestData.release(id = "x", externalId = "42", title = "Folklore").copy(
                coverLocalPath = "/data/covers/x.img",
                vinylColor = "marbled",
                vinylColorHex = "#8E2B1F",
            ),
        )
        collection.addToWishlist(id)

        val disc = (viewModel("42").settled() as ViewerState.Ready).disc

        assertEquals("Folklore", disc.title)
        assertEquals("Artista", disc.artist)
        assertEquals("/data/covers/x.img", disc.coverPath)
        assertEquals(VinylFinish.MARBLED, disc.vinyl.finish)
        assertEquals("#8E2B1F", disc.vinyl.hex)
    }

    // RF-10 · Escenario: Doble LP (el número de discos sale del formato guardado)
    @Test
    fun theNumberOfDiscsComesFromTheStoredFormat() = runBlocking {
        val formats = """[{"name":"Vinyl","quantity":2,"descriptions":["LP","Album"]},{"name":"CD","quantity":1}]"""
        val double = releases.saveSnapshot(TestData.release(id = "d", externalId = "2").copy(formatJson = formats))
        val single = releases.saveSnapshot(TestData.release(id = "s", externalId = "1"))
        val broken = releases.saveSnapshot(TestData.release(id = "b", externalId = "3").copy(formatJson = "no es json"))
        listOf(double, single, broken).forEach { collection.addToLibrary(it) }

        assertEquals(2, (viewModel("2").settled() as ViewerState.Ready).disc.discs)
        assertEquals(1, (viewModel("1").settled() as ViewerState.Ready).disc.discs)
        assertEquals(1, (viewModel("3").settled() as ViewerState.Ready).disc.discs)
    }

    // RF-10 · Escenario: Móvil que no puede con el 3D
    @Test
    fun aPhoneWithout3dGetsTheFlatViewer() = runBlocking {
        val id = releases.saveSnapshot(TestData.release(id = "w", externalId = "5"))
        collection.addToLibrary(id)
        val ready = viewModel("5", supports3d = false).settled() as ViewerState.Ready
        assertEquals(false, ready.supports3d)
    }

    // RF-10 · Escenario: Edición sin guardar
    @Test
    fun aRecordThatIsNotSavedHasNoViewer() = runBlocking {
        releases.saveSnapshot(TestData.release(id = "y", externalId = "7"))
        assertEquals(ViewerState.NotSaved, viewModel("7").settled())
    }

    @Test
    fun removingTheRecordClosesTheViewerState() = runBlocking {
        val id = releases.saveSnapshot(TestData.release(id = "z", externalId = "9"))
        collection.addToLibrary(id)
        val vm = viewModel("9")
        vm.settled()

        collection.remove(id)

        assertEquals(ViewerState.NotSaved, withTimeout(5_000) { vm.state.first { it == ViewerState.NotSaved } })
    }
}
