package com.bibliovinilo.data.repository

import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.data.db.ReleaseDao
import com.bibliovinilo.data.db.ReleaseEntity
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.spotify.SpotifyAlbumFinder
import com.bibliovinilo.domain.spotify.SpotifyLink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/** T-S3 / RF-11: caché del enlace de Spotify en la edición guardada. */
class CachedSpotifyLinkResolverTest {

    private val now = Instant.parse("2026-12-16T10:00:00Z")
    private val album = SpotifyLink.Album("https://open.spotify.com/album/2fenSS68JI1h4Fo296JfGr")
    private val search = SpotifyLink.Search("https://open.spotify.com/search/Taylor%20Swift%20folklore")

    private val detail = ReleaseDetail(
        source = CatalogSourceId.DISCOGS, externalId = "15640599", masterId = null, title = "folklore",
        artistDisplay = "Taylor Swift", isVarious = false, year = 2020, country = null, released = null,
        labels = emptyList(), barcodes = emptyList(), identifiers = emptyList(), formats = emptyList(),
        genres = emptyList(), styles = emptyList(), tracklist = emptyList(), credits = emptyList(),
        notes = null, images = emptyList(), sourceUrl = null, rawJson = "{}",
    )

    private val saved = ReleaseEntity(
        id = "r1", source = CatalogSource.DISCOGS, externalId = "15640599", title = "folklore",
        artistDisplay = "Taylor Swift", artistSort = "taylor swift", titleSort = "folklore", fetchedAt = 0,
    )

    private class FakeDao(var row: ReleaseEntity?) : ReleaseDao {
        override suspend fun insert(release: ReleaseEntity) = error("no usado")
        override suspend fun update(release: ReleaseEntity) = error("no usado")
        override suspend fun delete(release: ReleaseEntity) = error("no usado")
        override suspend fun getById(id: String) = row?.takeIf { it.id == id }
        override suspend fun findByExternalId(source: CatalogSource, externalId: String) =
            row?.takeIf { it.source == source && it.externalId == externalId }
        override suspend fun getOrphans() = emptyList<ReleaseEntity>()
        override suspend fun setSpotify(id: String, url: String?, checkedAt: Long) {
            row = row?.takeIf { it.id == id }?.copy(spotifyAlbumUrl = url, spotifyCheckedAt = checkedAt)
        }
    }

    private class FakeFinder(var result: SpotifyLink.Album?, var error: CatalogException? = null) : SpotifyAlbumFinder {
        var calls = 0
        override suspend fun findAlbum(detail: ReleaseDetail): SpotifyLink.Album? {
            calls++
            error?.let { throw it }
            return result
        }
    }

    private fun resolver(finder: SpotifyAlbumFinder, dao: ReleaseDao, at: Instant = now) =
        CachedSpotifyLinkResolver(finder, dao, Clock.fixed(at, ZoneOffset.UTC))

    // RF-11 · Escenario: Resultado guardado
    @Test
    fun `a saved edition remembers its album and does not ask again`() = runTest {
        val dao = FakeDao(saved)
        val finder = FakeFinder(album)

        assertEquals(album, resolver(finder, dao).resolve(detail))
        assertEquals(album.url, dao.row?.spotifyAlbumUrl)
        assertEquals(now.toEpochMilli(), dao.row?.spotifyCheckedAt)

        finder.result = null
        assertEquals(album, resolver(finder, dao, now.plus(Duration.ofDays(400))).resolve(detail))
        assertEquals(1, finder.calls)
    }

    // RF-11 · Escenarios: Álbum no encontrado y Reintento pasados 30 días
    @Test
    fun `not found opens the search and is retried after 30 days`() = runTest {
        val dao = FakeDao(saved)
        val finder = FakeFinder(null)

        assertEquals(search, resolver(finder, dao).resolve(detail))
        assertEquals(now.toEpochMilli(), dao.row?.spotifyCheckedAt)
        assertNull(dao.row?.spotifyAlbumUrl)

        assertEquals(search, resolver(finder, dao, now.plus(Duration.ofDays(29))).resolve(detail))
        assertEquals(1, finder.calls)

        finder.result = album
        val later = now.plus(Duration.ofDays(31))
        assertEquals(album, resolver(finder, dao, later).resolve(detail))
        assertEquals(2, finder.calls)
        assertEquals(later.toEpochMilli(), dao.row?.spotifyCheckedAt)
    }

    // RF-11 · Escenario: Sin conexión
    @Test
    fun `without connection the search opens and nothing is saved`() = runTest {
        val dao = FakeDao(saved)
        val finder = FakeFinder(album, error = CatalogException.Network(IOException("sin red")))

        assertEquals(search, resolver(finder, dao).resolve(detail))
        assertNull(dao.row?.spotifyCheckedAt)

        finder.error = null
        assertEquals(album, resolver(finder, dao).resolve(detail))
        assertEquals(2, finder.calls)
    }

    @Test
    fun `an edition in no list is looked up every time and not stored`() = runTest {
        val dao = FakeDao(null)
        val finder = FakeFinder(album)

        assertEquals(album, resolver(finder, dao).resolve(detail))
        assertEquals(album, resolver(finder, dao).resolve(detail))
        assertEquals(2, finder.calls)
    }
}
