package com.bibliovinilo.domain.spotify

import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-S1 / RF-11: búsqueda de respaldo y coincidencia fiable. */
class SpotifyLinkTest {

    private fun detail(artist: String, title: String, various: Boolean = false) = ReleaseDetail(
        source = CatalogSourceId.DISCOGS, externalId = "1", masterId = null, title = title,
        artistDisplay = artist, isVarious = various, year = null, country = null, released = null,
        labels = emptyList(), barcodes = emptyList(), identifiers = emptyList(), formats = emptyList(),
        genres = emptyList(), styles = emptyList(), tracklist = emptyList(), credits = emptyList(),
        notes = null, images = emptyList(), sourceUrl = null, rawJson = "{}",
    )

    // RF-11 · Escenario: Álbum no encontrado → búsqueda con artista y título
    @Test
    fun `the fallback searches Spotify for artist and title`() {
        assertEquals(
            "https://open.spotify.com/search/Vetusta%20Morla%20Mapas",
            SpotifyLink.searchFor(detail("Vetusta Morla", "Mapas")).url,
        )
        assertEquals(
            "https://open.spotify.com/search/Nirvana%20Nevermind",
            SpotifyLink.searchFor(detail("Nirvana (2)", "Nevermind")).url,
        )
        assertEquals(
            "https://open.spotify.com/search/Ros%C3%A1lia%20%26%20Co%20Motomami%3F",
            SpotifyLink.searchFor(detail("Rosália & Co", "Motomami?")).url,
        )
        assertEquals("https://open.spotify.com/search/Now%2033", SpotifyLink.searchFor(detail("Various", "Now 33", various = true)).url)
    }

    @Test
    fun `only Spotify album links are accepted`() {
        assertEquals(
            "https://open.spotify.com/album/2fenSS68JI1h4Fo296JfGr",
            SpotifyLink.albumOrNull("http://open.spotify.com/album/2fenSS68JI1h4Fo296JfGr")?.url,
        )
        assertNull(SpotifyLink.albumOrNull("https://open.spotify.com/artist/06HL4z0CvFAxyc27GXpf02"))
        assertNull(SpotifyLink.albumOrNull("https://open.spotify.com/album/"))
        assertNull(SpotifyLink.albumOrNull(null))
    }

    @Test
    fun `a reliable match ignores case, accents and edition suffixes`() {
        assertTrue(SpotifyMatching.isReliable("Taylor Swift", "Folklore", "Taylor Swift", "folklore"))
        assertTrue(SpotifyMatching.isReliable("Rosalía", "MOTOMAMI", "Rosalia", "Motomami"))
        assertTrue(SpotifyMatching.isReliable("Nirvana (2)", "Nevermind (Remastered)", "Nirvana", "Nevermind"))
        assertTrue(SpotifyMatching.isReliable("Hozier", "Wasteland, Baby! (Deluxe Edition)", "Hozier", "Wasteland, Baby!"))
        assertTrue(SpotifyMatching.isReliable("Pink Floyd", "The Dark Side Of The Moon - 2011 Remastered Version", "Pink Floyd", "The Dark Side of the Moon"))
        assertTrue(SpotifyMatching.isReliable("Simon & Garfunkel", "Bookends", "Simon and Garfunkel", "Bookends"))
        assertTrue(SpotifyMatching.isReliable("Lorde", "Melodrama Deluxe", "Lorde", "Melodrama"))
    }

    // RF-11 · Escenario: Coincidencia no fiable
    @Test
    fun `another title or artist is not a reliable match`() {
        assertFalse(SpotifyMatching.isReliable("Taylor Swift", "evermore", "Taylor Swift", "folklore"))
        assertFalse(SpotifyMatching.isReliable("Taylor Swift", "folklore", "Taylor Swift", "folklore: the long pond studio sessions"))
        assertFalse(SpotifyMatching.isReliable("Taylor Swift", "folklore", "Tay Swift Tribute", "folklore"))
    }
}
