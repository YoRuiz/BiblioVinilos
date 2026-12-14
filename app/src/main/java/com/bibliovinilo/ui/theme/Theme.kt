package com.bibliovinilo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta fija de la especificación §5. Sin colores dinámicos del sistema (RNF-07).
// Versión mínima para T-00; T-02 completa tipografía (DM Sans), formas y componentes.
object BiblioPalette {
    val WallLight = Color(0xFFF4EEE6)
    val WallDark = Color(0xFF2A2420)
    val OakLight = Color(0xFFDDBF94)
    val Walnut = Color(0xFF4A3B2F)
    val Ink = Color(0xFF1F1C19)
    val Cream = Color(0xFFF4EEE6)
    val Sage = Color(0xFF5F7F50)
    val SageLight = Color(0xFF8FAF7E)
    val Coral = Color(0xFFEF5A3C)
    val Sun = Color(0xFFF6C945)
    val Sky = Color(0xFF6FA8DC)
    val Bubblegum = Color(0xFFF49AC1)
}

private val LightColors = lightColorScheme(
    primary = BiblioPalette.Coral,
    onPrimary = Color.White,
    secondary = BiblioPalette.Sage,
    onSecondary = Color.White,
    tertiary = BiblioPalette.Sky,
    background = BiblioPalette.WallLight,
    onBackground = BiblioPalette.Ink,
    surface = BiblioPalette.WallLight,
    onSurface = BiblioPalette.Ink,
    surfaceContainer = BiblioPalette.OakLight,
    secondaryContainer = BiblioPalette.Sun,
    onSecondaryContainer = BiblioPalette.Ink,
)

private val DarkColors = darkColorScheme(
    primary = BiblioPalette.Coral,
    onPrimary = Color.White,
    secondary = BiblioPalette.SageLight,
    onSecondary = BiblioPalette.Ink,
    tertiary = BiblioPalette.Sky,
    background = BiblioPalette.WallDark,
    onBackground = BiblioPalette.Cream,
    surface = BiblioPalette.WallDark,
    onSurface = BiblioPalette.Cream,
    surfaceContainer = BiblioPalette.Walnut,
    secondaryContainer = BiblioPalette.Sun,
    onSecondaryContainer = BiblioPalette.Ink,
)

@Composable
fun BiblioViniloTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
