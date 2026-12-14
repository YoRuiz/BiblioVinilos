package com.bibliovinilo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/** Relación de contraste WCAG 2.x entre dos colores opacos (1.0 … 21.0). */
fun contrastRatio(a: Color, b: Color): Double {
    val la = a.luminance().toDouble()
    val lb = b.luminance().toDouble()
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

/** Umbrales AA (RNF-06). */
object Wcag {
    const val AA_NORMAL_TEXT = 4.5
    const val AA_LARGE_TEXT_OR_UI = 3.0
}
