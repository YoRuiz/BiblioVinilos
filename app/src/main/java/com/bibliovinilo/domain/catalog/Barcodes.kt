package com.bibliovinilo.domain.catalog

/** Códigos de barras admitidos (RF-01): EAN-13, UPC-A y EAN-8. */
object Barcodes {
    private val VALID_LENGTHS = setOf(8, 12, 13)

    /**
     * Deja solo los dígitos ("5 099902 987613" → "5099902987613") o devuelve `null` si no
     * parece un código de producto. Discogs ignora el filtro con códigos absurdos como
     * "0000000000000" y devuelve millones de ediciones al azar: no deben llegar a la búsqueda.
     */
    fun normalize(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != raw.count { !it.isWhitespace() && it != '-' }) return null
        if (digits.length !in VALID_LENGTHS) return null
        if (digits.all { it == '0' }) return null
        return digits
    }

    /**
     * Comprueba el dígito de control GS1 de un EAN-13, UPC-A o EAN-8 ya normalizado.
     * Lo usa el escáner para descartar lecturas parciales o erróneas de la cámara.
     */
    fun hasValidCheckDigit(code: String): Boolean {
        if (code.length !in VALID_LENGTHS || !code.all { it.isDigit() }) return false
        val digits = code.map { it - '0' }
        val payload = digits.dropLast(1)
        // Desde la derecha, sin el dígito de control: pesos 3, 1, 3, 1…
        val sum = payload.asReversed().mapIndexed { i, d -> if (i % 2 == 0) d * 3 else d }.sum()
        return (10 - sum % 10) % 10 == digits.last()
    }
}
