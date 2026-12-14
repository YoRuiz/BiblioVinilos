package com.bibliovinilo.domain.catalog

import com.bibliovinilo.data.catalog.discogs.DiscogsMapper
import com.bibliovinilo.data.catalog.discogs.DiscogsRelease
import com.bibliovinilo.di.CatalogModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-40 / RF-04: textos de la ficha completa sobre una edición real (Discogs 9287809). */
class ReleaseFormattingTest {

    private val detail: ReleaseDetail by lazy {
        val raw = requireNotNull(javaClass.classLoader?.getResource("discogs/release_9287809.json")).readText()
        DiscogsMapper.toDetail(CatalogModule.provideJson().decodeFromString(DiscogsRelease.serializer(), raw), raw)
    }

    private fun vinyl(qty: Int?, vararg descriptions: String, name: String = "Vinyl") =
        ReleaseFormat(name, qty, null, descriptions.toList())

    @Test
    fun `format summary shows type, size, speed and number of discs`() {
        assertEquals("LP", formatSummary(detail.formats))
        assertEquals("2 × LP · 12\" · 33 ⅓ rpm", formatSummary(listOf(vinyl(2, "LP", "12\"", "33 ⅓ RPM", "Album"))))
        assertEquals("Single · 7\" · 45 rpm", formatSummary(listOf(vinyl(1, "7\"", "45 RPM", "Single"))))
        // MusicBrainz: el tamaño va en el nombre del soporte.
        assertEquals("2 × Vinilo · 12\"", formatSummary(listOf(vinyl(2, name = "12\" Vinyl"))))
        assertEquals("LP · 12\" + CD", formatSummary(listOf(vinyl(1, "LP", "12\""), ReleaseFormat("CD", 1, null, listOf("Album")))))
        assertNull(formatSummary(emptyList()))
        assertEquals(3, vinylDiscCount(listOf(vinyl(2), vinyl(1), ReleaseFormat("CD", 1, null, emptyList()))))
    }

    @Test
    fun `release date is written in spanish with the precision available`() {
        assertEquals("4 de noviembre de 2016", releaseDateLabel(detail.released))
        assertEquals("marzo de 1973", releaseDateLabel("1973-03"))
        assertEquals("marzo de 1973", releaseDateLabel("1973-03-00"))
        assertEquals("1973", releaseDateLabel("1973"))
        assertNull(releaseDateLabel("0"))
        assertNull(releaseDateLabel(null))
    }

    @Test
    fun `discogs markup is removed from the notes but bracketed text is kept`() {
        val notes = cleanCatalogMarkup(detail.notes).orEmpty()
        assertFalse(notes.contains("[r="))
        assertTrue(notes.contains("[Rectangular sticker]:"))
        assertTrue(notes.contains("sticker from in place"))
        assertEquals(
            "Mastered by Bernie Grundman at Pink Floyd Records. More info.",
            cleanCatalogMarkup("[b]Mastered[/b] by [a=Bernie Grundman] at [l=Pink Floyd Records]. [url=https://x.y]More info[/url].[a12345]"),
        )
        assertNull(cleanCatalogMarkup("  [r=1] "))
    }

    @Test
    fun `matrix identifiers come first, translated, and barcodes go apart`() {
        val lines = identifierLines(detail.identifiers)
        assertTrue(lines.none { it.value == "5099902987613" })
        assertEquals(IdentifierLine("Matriz", "PFRLP8-A", "Label side A"), lines.first())
        assertTrue(lines.takeWhile { it.label == "Matriz" }.size > 40)
        assertTrue(lines.any { it.label == "Sociedad de derechos" && it.value == "BUM/STE" })
        assertEquals("Otro", lines.last().label)
    }

    @Test
    fun `tracks are grouped by side`() {
        val groups = groupTracks(detail.tracklist)
        assertEquals(listOf("Cara A", "Cara B"), groups.map { it.title })
        assertEquals(listOf(5, 5), groups.map { it.tracks.size })
    }

    @Test
    fun `headings name their block and singles without numbers have sides`() {
        fun t(position: String, title: String = position, type: String = "track") = Track(position, title, null, type)
        val boxSet = groupTracks(listOf(t("", "Disco 1", "heading"), t("A1"), t("A2"), t("B1"), t("", "Disco 2", "heading"), t("C1")))
        assertEquals(listOf("Disco 1", "Cara B", "Disco 2"), boxSet.map { it.title })
        assertEquals(listOf("Cara A", "Cara B"), groupTracks(listOf(t("A"), t("B"))).map { it.title })
        assertEquals(listOf<String?>(null), groupTracks(listOf(t("1"), t("2"))).map { it.title })
    }

    @Test
    fun `credits are grouped by role`() {
        val lines = creditLines(
            listOf(
                Credit("James Guthrie", "Remastered By", null),
                Credit("Joel Plante", "Remastered By", null),
                Credit("Alan Parsons", "Engineer", "A1 to B5"),
            ),
        )
        assertEquals(
            listOf(CreditLine("Remastered By", "James Guthrie, Joel Plante"), CreditLine("Engineer", "Alan Parsons (A1 to B5)")),
            lines,
        )
        assertTrue(creditLines(detail.credits).isNotEmpty())
    }
}
