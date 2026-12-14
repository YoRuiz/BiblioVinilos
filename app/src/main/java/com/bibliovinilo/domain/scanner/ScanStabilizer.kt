package com.bibliovinilo.domain.scanner

import com.bibliovinilo.domain.catalog.Barcodes

/**
 * Convierte el flujo de lecturas de la cámara (varias por segundo) en **un único** código
 * fiable (RF-01):
 * - Solo EAN-13, UPC-A y EAN-8 con dígito de control correcto.
 * - El mismo código debe leerse [confirmations] veces seguidas, sin pausas de más de
 *   [maxGapMillis], para no lanzar búsquedas con lecturas sueltas de otro código cercano.
 * - Tras emitir, se bloquea hasta [reset] (al volver al escáner).
 *
 * Kotlin puro y con tiempo inyectado para poder probarlo sin cámara. No es seguro entre hilos:
 * se llama siempre desde el mismo ejecutor de análisis.
 */
class ScanStabilizer(
    private val confirmations: Int = 2,
    private val maxGapMillis: Long = 1_000,
) {
    private var candidate: String? = null
    private var count = 0
    private var lastSeenMillis = 0L
    private var emitted = false

    /** Devuelve el código cuando queda confirmado; `null` mientras tanto o si ya se emitió. */
    fun offer(rawValue: String?, nowMillis: Long): String? {
        if (emitted) return null
        val code = rawValue?.let(Barcodes::normalize)?.takeIf(Barcodes::hasValidCheckDigit) ?: return null
        if (code == candidate && nowMillis - lastSeenMillis <= maxGapMillis) {
            count++
        } else {
            candidate = code
            count = 1
        }
        lastSeenMillis = nowMillis
        if (count < confirmations) return null
        emitted = true
        return code
    }

    fun reset() {
        candidate = null
        count = 0
        emitted = false
    }
}
