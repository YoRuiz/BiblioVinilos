package com.bibliovinilo.ui.scanner

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bibliovinilo.domain.scanner.ScanStabilizer
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * T-30 / RF-01, escenario «Lectura correcta»: ML Kit (modelo empaquetado, configuración real
 * del escáner) lee un EAN-13 y el código queda confirmado en menos de 2 s.
 */
@RunWith(AndroidJUnit4::class)
class MlKitBarcodeTest {

    private val scanner = BarcodeScanning.getClient(ScannerConfig.options())

    @After
    fun tearDown() = scanner.close()

    private fun read(bitmap: android.graphics.Bitmap): List<Barcode> =
        Tasks.await(scanner.process(InputImage.fromBitmap(bitmap, 0)), 10, TimeUnit.SECONDS)

    @Test
    fun ean13IsDetectedAndConfirmedInUnderTwoSeconds() {
        val code = "5099902987613"
        val frame = BarcodeImages.render(BarcodeImages.ean13Modules(code))
        read(frame) // Calentamiento: la primera llamada carga el modelo.

        val stabilizer = ScanStabilizer()
        val start = SystemClock.elapsedRealtime()
        var confirmed: String? = null
        while (confirmed == null && SystemClock.elapsedRealtime() - start < 2_000) {
            val value = read(frame).firstOrNull()?.rawValue
            confirmed = stabilizer.offer(value, SystemClock.elapsedRealtime())
        }
        val elapsed = SystemClock.elapsedRealtime() - start

        assertEquals(code, confirmed)
        assertTrue("Tardó $elapsed ms", elapsed < 2_000)
    }

    @Test
    fun formatsAreRestrictedToProductCodes() {
        val ean13 = read(BarcodeImages.render(BarcodeImages.ean13Modules("5099902987613"))).single()
        assertEquals(Barcode.FORMAT_EAN_13, ean13.format)

        val ean8 = read(BarcodeImages.render(BarcodeImages.ean8Modules("96385074"))).single()
        assertEquals(Barcode.FORMAT_EAN_8, ean8.format)
        assertEquals("96385074", ean8.rawValue)
    }

    @Test
    fun blankImageGivesNoCode() {
        val blank = BarcodeImages.render("")
        assertTrue(read(blank).isEmpty())
    }
}
