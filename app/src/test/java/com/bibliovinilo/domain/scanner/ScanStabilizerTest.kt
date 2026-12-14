package com.bibliovinilo.domain.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-30 / RF-01: de las lecturas de la cámara a un único código fiable. */
class ScanStabilizerTest {

    private val darkSide = "5099902987613"

    @Test
    fun `two consecutive reads confirm the code well under 2 seconds`() {
        val stabilizer = ScanStabilizer()
        assertNull(stabilizer.offer(darkSide, nowMillis = 0))
        // ML Kit analiza varios fotogramas por segundo: la segunda lectura llega en ~100 ms.
        assertEquals(darkSide, stabilizer.offer(darkSide, nowMillis = 100))
    }

    @Test
    fun `the code is emitted only once until reset`() {
        val stabilizer = ScanStabilizer()
        stabilizer.offer(darkSide, 0)
        stabilizer.offer(darkSide, 100)
        assertNull(stabilizer.offer(darkSide, 200))
        stabilizer.reset()
        assertNull(stabilizer.offer(darkSide, 300))
        assertEquals(darkSide, stabilizer.offer(darkSide, 400))
    }

    @Test
    fun `a different code in between restarts the confirmation`() {
        val stabilizer = ScanStabilizer()
        stabilizer.offer(darkSide, 0)
        assertNull(stabilizer.offer("5099902988016", 100))
        assertEquals("5099902988016", stabilizer.offer("5099902988016", 200))
    }

    @Test
    fun `reads too far apart do not confirm`() {
        val stabilizer = ScanStabilizer()
        stabilizer.offer(darkSide, 0)
        assertNull(stabilizer.offer(darkSide, 1_500))
        assertEquals(darkSide, stabilizer.offer(darkSide, 1_600))
    }

    @Test
    fun `misreads with a wrong check digit are ignored`() {
        val stabilizer = ScanStabilizer()
        assertNull(stabilizer.offer("5099902987614", 0))
        assertNull(stabilizer.offer("5099902987614", 100))
        assertNull(stabilizer.offer(null, 200))
        assertNull(stabilizer.offer("ABC", 300))
    }

    @Test
    fun `upc-a and ean-8 are accepted`() {
        val upc = ScanStabilizer()
        upc.offer("888751842519", 0)
        assertEquals("888751842519", upc.offer("888751842519", 100))
        val ean8 = ScanStabilizer()
        ean8.offer("96385074", 0)
        assertEquals("96385074", ean8.offer("96385074", 100))
    }
}
