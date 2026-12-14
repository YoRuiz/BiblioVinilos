package com.bibliovinilo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.bibliovinilo.R

/** DM Sans (OFL), fuente variable incluida en la app (`res/font/dm_sans.ttf`). */
@OptIn(ExperimentalTextApi::class)
private fun dmSans(weight: FontWeight) = Font(
    resId = R.font.dm_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val DmSans = FontFamily(
    dmSans(FontWeight.Normal),
    dmSans(FontWeight.Medium),
    dmSans(FontWeight.SemiBold),
    dmSans(FontWeight.Bold),
    dmSans(FontWeight.ExtraBold),
)

private val Base = Typography()

/** Pesos gruesos para títulos, regular para el cuerpo (especificación §5). */
val BiblioTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = DmSans, fontWeight = FontWeight.ExtraBold),
    displayMedium = Base.displayMedium.copy(fontFamily = DmSans, fontWeight = FontWeight.ExtraBold),
    displaySmall = Base.displaySmall.copy(fontFamily = DmSans, fontWeight = FontWeight.ExtraBold),
    headlineLarge = Base.headlineLarge.copy(fontFamily = DmSans, fontWeight = FontWeight.Bold),
    headlineMedium = Base.headlineMedium.copy(fontFamily = DmSans, fontWeight = FontWeight.Bold),
    headlineSmall = Base.headlineSmall.copy(fontFamily = DmSans, fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontFamily = DmSans, fontWeight = FontWeight.Bold),
    titleMedium = Base.titleMedium.copy(fontFamily = DmSans, fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontFamily = DmSans, fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(fontFamily = DmSans),
    bodyMedium = Base.bodyMedium.copy(fontFamily = DmSans),
    bodySmall = Base.bodySmall.copy(fontFamily = DmSans),
    labelLarge = Base.labelLarge.copy(fontFamily = DmSans, fontWeight = FontWeight.Bold),
    labelMedium = Base.labelMedium.copy(fontFamily = DmSans, fontWeight = FontWeight.SemiBold),
    labelSmall = Base.labelSmall.copy(fontFamily = DmSans, fontWeight = FontWeight.SemiBold),
)
