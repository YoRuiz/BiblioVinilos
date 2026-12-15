package com.bibliovinilo.domain.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-72 / RF-15: reglas del PDF de la Wishlist. */
class WishlistPdfTest {

    private fun record(year: Int? = 1973, ean: String? = "5099902987613") =
        PdfRecord("The Dark Side Of The Moon", "Pink Floyd", year, ean, coverPath = null)

    @Test
    fun theDataLinesAreTitleAndArtistThenYearThenEan() {
        assertEquals(
            listOf("The Dark Side Of The Moon – Pink Floyd", "1973", "EAN: 5099902987613"),
            WishlistPdf.lines(record()),
        )
    }

    // RF-15 · Escenario: Disco sin carátula ni código (sin la línea "EAN")
    @Test
    fun withoutYearOrCodeThoseLinesAreLeftOut() {
        assertEquals(listOf("The Dark Side Of The Moon – Pink Floyd"), WishlistPdf.lines(record(year = null, ean = null)))
    }

    @Test
    fun theFirstValidCodeIsUsedAndAUpcBecomesAnEan13() {
        assertEquals("5099902987613", WishlistPdf.ean(listOf("5 099902 987613", "0602445790111")))
        // UPC-A de 12 cifras → EAN-13 con un 0 delante.
        assertEquals("0602445790111", WishlistPdf.ean(listOf("602445790111")))
        // Los que no son un código de producto o fallan el dígito de control no cuentan.
        assertEquals("5099902987613", WishlistPdf.ean(listOf("SHVL 804", "5099902987610", "5099902987613")))
        assertEquals("96385074", WishlistPdf.ean(listOf("96385074")))
        assertNull(WishlistPdf.ean(emptyList()))
        assertNull(WishlistPdf.ean(listOf("0000000000000")))
    }

    // RF-15 · Escenario: Exportar en lista
    @Test
    fun inListModeEveryCoverIsOnTheLeft() {
        assertTrue((0 until 7).all { WishlistPdf.coverOnLeft(it, PdfLayout.LIST) })
    }

    // RF-15 · Escenario: Exportar alterna (también de una página a la siguiente)
    @Test
    fun inAlternateModeCoversSwapSidesThroughTheWholeList() {
        assertTrue(WishlistPdf.coverOnLeft(0, PdfLayout.ALTERNATE))
        assertFalse(WishlistPdf.coverOnLeft(1, PdfLayout.ALTERNATE))
        assertTrue(WishlistPdf.coverOnLeft(2, PdfLayout.ALTERNATE))
        assertFalse(WishlistPdf.coverOnLeft(WishlistPdf.RECORDS_PER_PAGE, PdfLayout.ALTERNATE))
    }

    @Test
    fun recordsAreSplitIntoPagesInOrder() {
        val pages = WishlistPdf.pages((1..12).toList())
        assertEquals(listOf(listOf(1, 2, 3, 4, 5), listOf(6, 7, 8, 9, 10), listOf(11, 12)), pages)
        assertTrue(WishlistPdf.pages(emptyList<Int>()).isEmpty())
    }

    @Test
    fun theFileIsNamedAfterTheDate() {
        assertEquals("wishlist-2026-12-15.pdf", WishlistPdf.fileName("2026-12-15"))
    }
}
