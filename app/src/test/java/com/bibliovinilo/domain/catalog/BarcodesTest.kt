package com.bibliovinilo.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-21 / RF-01: EAN-13, UPC-A y EAN-8. */
class BarcodesTest {
    @Test
    fun `valid codes keep only their digits`() {
        assertEquals("5099902987613", Barcodes.normalize("5 099902 987613"))
        assertEquals("888751842519", Barcodes.normalize("8 88751 84251 9"))
        assertEquals("96385074", Barcodes.normalize("9638-5074"))
    }

    @Test
    fun `non product codes are rejected`() {
        assertNull(Barcodes.normalize("0000000000000"))
        assertNull(Barcodes.normalize("12345"))
        assertNull(Barcodes.normalize("SHVL 804"))
        assertNull(Barcodes.normalize("50999029876131"))
        assertNull(Barcodes.normalize(""))
    }

    @Test
    fun `check digit is validated for ean-13, upc-a and ean-8`() {
        assertEquals(true, Barcodes.hasValidCheckDigit("5099902987613"))
        assertEquals(true, Barcodes.hasValidCheckDigit("5099902988016"))
        assertEquals(true, Barcodes.hasValidCheckDigit("888751842519"))
        assertEquals(true, Barcodes.hasValidCheckDigit("4006381333931"))
        assertEquals(true, Barcodes.hasValidCheckDigit("96385074"))
        assertEquals(false, Barcodes.hasValidCheckDigit("5099902987614"))
        assertEquals(false, Barcodes.hasValidCheckDigit("12345"))
        assertEquals(false, Barcodes.hasValidCheckDigit("50999029876a3"))
    }
}
