package com.bibliovinilo.ui.search

import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseFormat
import com.bibliovinilo.domain.catalog.ReleaseSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-31 / RF-02: cada candidata se distingue por país, año, sello, n.º de catálogo y particularidades. */
class EditionCandidateTest {

    private fun summary(formats: List<ReleaseFormat>, country: String? = "UK", year: Int? = 2016, thumb: String? = "t", cover: String? = "c") =
        ReleaseSummary(
            CatalogSourceId.DISCOGS, "1", null, "Pink Floyd", "The Dark Side Of The Moon", year, country,
            "Pink Floyd Records", "PFRLP8", formats, thumb, cover,
        )

    @Test
    fun `details line joins country, year, label and catalog number`() {
        val candidate = summary(emptyList()).toCandidate()
        assertEquals("Reino Unido · 2016 · Pink Floyd Records · PFRLP8", candidate.details)
        assertEquals("Reino Unido · Pink Floyd Records · PFRLP8", summary(emptyList(), year = null).toCandidate().details)
    }

    @Test
    fun `highlights start with the vinyl colour and are capped at three`() {
        val formats = listOf(
            ReleaseFormat("Vinyl", 1, "Blue Translucent, 180g, Die-Cut Sleeve", listOf("LP", "Limited Edition", "Reissue", "Mono")),
        )
        val candidate = summary(formats).toCandidate()
        assertEquals(listOf("Vinilo azul transparente", "180 g", "Edición limitada"), candidate.highlights)
        assertEquals("#1E5AA8", candidate.vinylHex)
    }

    @Test
    fun `plain black vinyl has no colour mark`() {
        val candidate = summary(listOf(ReleaseFormat("Vinyl", 1, "180g", listOf("LP")))).toCandidate()
        assertNull(candidate.vinylHex)
        assertEquals(listOf("180 g"), candidate.highlights)
    }

    @Test
    fun `cover is used when there is no thumbnail`() {
        assertEquals("c", summary(emptyList(), thumb = null).toCandidate().thumbUrl)
    }

    @Test
    fun `the work is kept to reach the other editions`() {
        assertEquals(null, summary(emptyList()).toCandidate().workId)
        assertEquals("10362", summary(emptyList()).copy(masterId = "10362").toCandidate().workId)
    }
}
