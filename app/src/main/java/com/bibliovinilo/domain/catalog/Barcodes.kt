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
}
