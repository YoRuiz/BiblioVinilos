package com.bibliovinilo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bibliovinilo.ui.theme.BiblioPalette as P
import com.bibliovinilo.ui.theme.DerivedTones as D

// Todos los roles se definen explícitamente: los no definidos caerían en el morado base de Material.
internal val LightColors: ColorScheme = lightColorScheme(
    primary = P.Coral,
    onPrimary = P.Ink,
    primaryContainer = P.Sun,
    onPrimaryContainer = P.Ink,
    inversePrimary = P.Coral,
    secondary = P.Sage,
    onSecondary = Color.White,
    secondaryContainer = P.Sun,
    onSecondaryContainer = P.Ink,
    tertiary = P.Sky,
    onTertiary = P.Ink,
    tertiaryContainer = P.Bubblegum,
    onTertiaryContainer = P.Ink,
    background = P.Wall,
    onBackground = P.Ink,
    surface = P.Wall,
    onSurface = P.Ink,
    surfaceVariant = D.OakSoft,
    onSurfaceVariant = D.InkSoft,
    surfaceTint = Color.Transparent,
    inverseSurface = P.Ink,
    inverseOnSurface = P.Cream,
    error = P.Coral,
    onError = P.Ink,
    errorContainer = P.Bubblegum,
    onErrorContainer = P.Ink,
    outline = D.InkOutline,
    outlineVariant = D.InkOutlineVariant,
    scrim = Color.Black,
    surfaceBright = P.Wall,
    surfaceDim = D.OakMedium,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = P.Wall,
    surfaceContainer = P.Oak,
    surfaceContainerHigh = P.Oak,
    surfaceContainerHighest = P.Oak,
    // Roles "fixed": iguales en claro y oscuro.
    primaryFixed = P.Coral,
    primaryFixedDim = P.Coral,
    onPrimaryFixed = P.Ink,
    onPrimaryFixedVariant = P.Ink,
    secondaryFixed = P.Sun,
    secondaryFixedDim = P.Sun,
    onSecondaryFixed = P.Ink,
    onSecondaryFixedVariant = P.Ink,
    tertiaryFixed = P.Sky,
    tertiaryFixedDim = P.Sky,
    onTertiaryFixed = P.Ink,
    onTertiaryFixedVariant = P.Ink,
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = P.Coral,
    onPrimary = P.Ink,
    primaryContainer = P.Sun,
    onPrimaryContainer = P.Ink,
    inversePrimary = P.Coral,
    secondary = P.SageLight,
    onSecondary = P.Ink,
    secondaryContainer = P.Sun,
    onSecondaryContainer = P.Ink,
    tertiary = P.Sky,
    onTertiary = P.Ink,
    tertiaryContainer = P.Bubblegum,
    onTertiaryContainer = P.Ink,
    background = P.WallDark,
    onBackground = P.Cream,
    surface = P.WallDark,
    onSurface = P.Cream,
    surfaceVariant = D.WalnutSoft,
    onSurfaceVariant = D.CreamSoft,
    surfaceTint = Color.Transparent,
    inverseSurface = P.Cream,
    inverseOnSurface = P.Ink,
    error = P.Coral,
    onError = P.Ink,
    errorContainer = P.Bubblegum,
    onErrorContainer = P.Ink,
    outline = D.CreamOutline,
    outlineVariant = D.CreamOutlineVariant,
    scrim = Color.Black,
    surfaceBright = P.Walnut,
    surfaceDim = P.WallDark,
    surfaceContainerLowest = P.WallDark,
    surfaceContainerLow = D.WalnutSoft,
    surfaceContainer = P.Walnut,
    surfaceContainerHigh = P.Walnut,
    surfaceContainerHighest = P.Walnut,
    // Roles "fixed": iguales en claro y oscuro.
    primaryFixed = P.Coral,
    primaryFixedDim = P.Coral,
    onPrimaryFixed = P.Ink,
    onPrimaryFixedVariant = P.Ink,
    secondaryFixed = P.Sun,
    secondaryFixedDim = P.Sun,
    onSecondaryFixed = P.Ink,
    onSecondaryFixedVariant = P.Ink,
    tertiaryFixed = P.Sky,
    tertiaryFixedDim = P.Sky,
    onTertiaryFixed = P.Ink,
    onTertiaryFixedVariant = P.Ink,
)

/** Tema de BiblioVinilos: claro/oscuro según el sistema (RNF-07), paleta fija, DM Sans. */
@Composable
fun BiblioViniloTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BiblioTypography,
        shapes = BiblioShapes,
        content = content,
    )
}
