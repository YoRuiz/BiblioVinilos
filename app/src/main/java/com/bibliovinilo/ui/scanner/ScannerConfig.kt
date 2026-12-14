package com.bibliovinilo.ui.scanner

import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode

/** Configuración de ML Kit compartida por el escáner y sus tests (RF-01, ADR-004). */
object ScannerConfig {

    /**
     * Solo los códigos de producto de los discos. Sin `setZoomSuggestionOptions`: el autozoom
     * queda desactivado y ML Kit no envía sus datos de sesión y zoom (ADR-004).
     */
    fun options(): BarcodeScannerOptions = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_UPC_A, Barcode.FORMAT_EAN_8)
        .build()
}
