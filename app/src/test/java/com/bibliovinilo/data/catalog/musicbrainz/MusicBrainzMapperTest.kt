package com.bibliovinilo.data.catalog.musicbrainz

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-22: reglas de mapeo y consultas de MusicBrainz. */
class MusicBrainzMapperTest {

    @Test
    fun `artist credits keep their join phrases`() {
        val credits = listOf(
            MbArtistCredit("Simon", " & "),
            MbArtistCredit("Garfunkel", ""),
        )
        assertEquals("Simon & Garfunkel", MusicBrainzMapper.artistDisplay(credits))
    }

    @Test
    fun `year comes from partial dates`() {
        assertEquals(2016, MusicBrainzMapper.yearOf("2016-11-04"))
        assertEquals(2013, MusicBrainzMapper.yearOf("2013"))
        assertEquals(null, MusicBrainzMapper.yearOf(null))
        assertEquals(null, MusicBrainzMapper.yearOf(""))
    }

    @Test
    fun `durations are rounded to seconds`() {
        assertEquals("1:08", MusicBrainzMapper.formatDuration(68_000))
        assertEquals("7:03", MusicBrainzMapper.formatDuration(422_600))
        assertEquals("0:00", MusicBrainzMapper.formatDuration(0))
    }

    @Test
    fun `cover art urls are upgraded to https`() {
        assertEquals("https://coverartarchive.org/x.jpg", MusicBrainzMapper.https("http://coverartarchive.org/x.jpg"))
        assertEquals("https://a.org/y.jpg", MusicBrainzMapper.https("https://a.org/y.jpg"))
    }

    @Test
    fun `lucene special characters are escaped`() {
        assertEquals("AC\\/DC", MusicBrainzQueries.escape("AC/DC"))
        assertEquals("\\(What's\\)", MusicBrainzQueries.escape("(What's)"))
        assertEquals("a\\:b", MusicBrainzQueries.escape("a:b"))
    }
}
