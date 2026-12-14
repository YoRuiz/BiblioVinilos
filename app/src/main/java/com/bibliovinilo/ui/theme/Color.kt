package com.bibliovinilo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Paleta fija de la especificación §5 (sin colores dinámicos del sistema, RNF-07).
 *
 * Regla de accesibilidad (RNF-06, contraste AA): el texto siempre es Tinta o Crema.
 * Los acentos pop se usan como relleno con texto en Tinta, nunca como color de texto
 * pequeño. Los neutros secundarios son mezclas de Tinta/Crema con el fondo, no tonos nuevos.
 */
object BiblioPalette {
    // Claro
    val Wall = Color(0xFFF4EEE6)
    val Oak = Color(0xFFDDBF94)
    val Ink = Color(0xFF1F1C19)
    val Sage = Color(0xFF5F7F50)

    // Oscuro
    val WallDark = Color(0xFF2A2420)
    val Walnut = Color(0xFF4A3B2F)
    val Cream = Color(0xFFF4EEE6)
    val SageLight = Color(0xFF8FAF7E)

    // Acentos pop (comunes)
    val Coral = Color(0xFFEF5A3C)
    val Sun = Color(0xFFF6C945)
    val Sky = Color(0xFF6FA8DC)
    val Bubblegum = Color(0xFFF49AC1)
}

/** Tonos derivados por mezcla de la paleta. */
internal object DerivedTones {
    val InkSoft = lerp(BiblioPalette.Wall, BiblioPalette.Ink, 0.80f)
    val InkOutline = lerp(BiblioPalette.Wall, BiblioPalette.Ink, 0.55f)
    val InkOutlineVariant = lerp(BiblioPalette.Wall, BiblioPalette.Ink, 0.15f)
    val OakSoft = lerp(BiblioPalette.Wall, BiblioPalette.Oak, 0.35f)
    val OakMedium = lerp(BiblioPalette.Wall, BiblioPalette.Oak, 0.60f)

    val CreamSoft = lerp(BiblioPalette.WallDark, BiblioPalette.Cream, 0.75f)
    val CreamOutline = lerp(BiblioPalette.WallDark, BiblioPalette.Cream, 0.50f)
    val CreamOutlineVariant = lerp(BiblioPalette.WallDark, BiblioPalette.Cream, 0.18f)
    val WalnutSoft = lerp(BiblioPalette.WallDark, BiblioPalette.Walnut, 0.50f)
}
