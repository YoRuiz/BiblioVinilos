package com.bibliovinilo.data.catalog.discogs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-21: reglas de mapeo que no cubren los fixtures. */
class DiscogsMapperTest {

    @Test
    fun `artists are joined with Discogs connectors and without disambiguation`() {
        val artists = listOf(
            DiscogsArtist(name = "Nirvana (2)", join = "&"),
            DiscogsArtist(name = "Björk", join = ","),
            DiscogsArtist(name = "Rosalía", join = "Feat."),
            DiscogsArtist(name = "Bad Bunny"),
        )
        assertEquals("Nirvana & Björk, Rosalía Feat. Bad Bunny", DiscogsMapper.artistDisplay(artists))
    }

    @Test
    fun `search title is split on the first separator`() {
        assertEquals("Nirvana" to "Nevermind", DiscogsMapper.splitArtistTitle("Nirvana (2) - Nevermind"))
        assertEquals("Various" to "Nuggets - Vol. 1", DiscogsMapper.splitArtistTitle("Various - Nuggets - Vol. 1"))
        assertEquals("" to "Sin artista", DiscogsMapper.splitArtistTitle("Sin artista"))
    }

    @Test
    fun `various artists compilations are detected`() {
        val various = DiscogsRelease(id = 1, artists = listOf(DiscogsArtist(id = 194, name = "Various")))
        val band = DiscogsRelease(id = 2, artists = listOf(DiscogsArtist(id = 45467, name = "Pink Floyd")))
        assertTrue(DiscogsMapper.toDetail(various, "{}").isVarious)
        assertFalse(DiscogsMapper.toDetail(band, "{}").isVarious)
    }

    @Test
    fun `unknown year and placeholder values become null`() {
        val release = DiscogsRelease(
            id = 3,
            year = 0,
            country = "",
            labels = listOf(DiscogsLabel("Not On Label", "none")),
            masterId = 0,
        )
        val detail = DiscogsMapper.toDetail(release, "{}")
        assertEquals(null, detail.year)
        assertEquals(null, detail.country)
        assertEquals(null, detail.masterId)
        assertEquals(null, detail.labels.single().catalogNumber)
    }
}
