package com.bibliovinilo.data.images

import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T-41 / RNF-10: portadas guardadas en el dispositivo al añadir un disco. */
class CoverStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private lateinit var dir: File
    private lateinit var store: CoverStore
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3, 0xFF.toByte(), 0xD9.toByte())

    @Before
    fun setUp() {
        server.start()
        dir = File(folder.root, CoverStore.DIR_NAME)
        store = CoverStore(dir, OkHttpClient(), UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `the cover is saved under the release id`() = runTest {
        server.enqueue(MockResponse.Builder().body(Buffer().write(jpeg)).build())

        val path = store.download("r1", server.url("/images/cover.jpg").toString())

        assertEquals(File(dir, "r1.img").absolutePath, path)
        assertArrayEquals(jpeg, File(dir, "r1.img").readBytes())
        assertEquals("/images/cover.jpg", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `a failed download leaves nothing behind (P-03)`() = runTest {
        server.enqueue(MockResponse.Builder().code(404).build())
        assertNull(store.download("r1", server.url("/missing.jpg").toString()))

        server.enqueue(MockResponse.Builder().body("").build())
        assertNull(store.download("r1", server.url("/empty.jpg").toString()))

        assertNull(store.download("r1", "no es una url"))
        assertEquals(emptyList<String>(), dir.list().orEmpty().toList())
    }

    @Test
    fun `no connection means no local cover`() = runTest {
        val url = server.url("/cover.jpg").toString()
        server.close()
        assertNull(store.download("r1", url))
        assertFalse(store.fileFor("r1").exists())
    }

    @Test
    fun `a cover can be deleted`() = runTest {
        server.enqueue(MockResponse.Builder().body(Buffer().write(jpeg)).build())
        store.download("r1", server.url("/cover.jpg").toString())

        store.delete("r1")
        store.delete("does-not-exist")

        assertFalse(store.fileFor("r1").exists())
    }
}
