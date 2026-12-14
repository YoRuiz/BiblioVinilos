package com.bibliovinilo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-02: paleta fija con contraste AA (RNF-06) en claro y oscuro (RNF-07). */
class ThemeColorsTest {

    private val schemes = mapOf("claro" to LightColors, "oscuro" to DarkColors)

    private fun textPairs(s: ColorScheme) = mapOf(
        "onBackground/background" to (s.onBackground to s.background),
        "onSurface/surface" to (s.onSurface to s.surface),
        "onSurface/surfaceContainer" to (s.onSurface to s.surfaceContainer),
        "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
        "onSurfaceVariant/surfaceContainer" to (s.onSurfaceVariant to s.surfaceContainer),
        "onSurfaceVariant/surfaceVariant" to (s.onSurfaceVariant to s.surfaceVariant),
        "onPrimary/primary" to (s.onPrimary to s.primary),
        "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
        "onSecondary/secondary" to (s.onSecondary to s.secondary),
        "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
        "onTertiary/tertiary" to (s.onTertiary to s.tertiary),
        "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
        "onError/error" to (s.onError to s.error),
        "onErrorContainer/errorContainer" to (s.onErrorContainer to s.errorContainer),
        "inverseOnSurface/inverseSurface" to (s.inverseOnSurface to s.inverseSurface),
    )

    @Test
    fun `all text pairs meet AA for normal text`() {
        val failures = schemes.flatMap { (name, scheme) ->
            textPairs(scheme).mapNotNull { (pair, colors) ->
                val ratio = contrastRatio(colors.first, colors.second)
                "$name $pair = ${"%.2f".format(ratio)}".takeIf { ratio < Wcag.AA_NORMAL_TEXT }
            }
        }
        assertTrue("Pares sin contraste AA: $failures", failures.isEmpty())
    }

    @Test
    fun `outline is visible against background (UI component contrast)`() {
        schemes.forEach { (name, s) ->
            val ratio = contrastRatio(s.outline, s.background)
            assertTrue("$name outline = $ratio", ratio >= Wcag.AA_LARGE_TEXT_OR_UI)
        }
    }

    @Test
    fun `fixed palette from spec section 5 is used`() {
        assertEquals(BiblioPalette.Wall, LightColors.background)
        assertEquals(BiblioPalette.WallDark, DarkColors.background)
        assertEquals(BiblioPalette.Oak, LightColors.surfaceContainer)
        assertEquals(BiblioPalette.Walnut, DarkColors.surfaceContainer)
        assertEquals(BiblioPalette.Ink, LightColors.onBackground)
        assertEquals(BiblioPalette.Cream, DarkColors.onBackground)
        assertEquals(BiblioPalette.Coral, LightColors.primary)
        assertEquals(Color(0xFFEF5A3C), BiblioPalette.Coral)
    }

    @Test
    fun `no role falls back to the default Material palette`() {
        // Ningún rol debe quedarse con el color base de Material (morado): identidad fija (RNF-07).
        // El blanco y el negro forman parte del diseño y coinciden con Material por casualidad.
        val allowedEqual = setOf("claro Scrim", "oscuro Scrim", "claro OnSecondary", "claro SurfaceContainerLowest")
        val leaks = listOf(
            "claro" to (LightColors to lightColorScheme()),
            "oscuro" to (DarkColors to darkColorScheme()),
        ).flatMap { (name, pair) ->
            val (ours, default) = pair
            colorGetters().mapNotNull { (role, getter) ->
                val same = getter.invoke(ours) == getter.invoke(default)
                "$name $role".takeIf { same && it !in allowedEqual }
            }
        }
        assertTrue("Roles con el color por defecto de Material: $leaks", leaks.isEmpty())
    }

    /** Getters de `ColorScheme` que devuelven un `Color` (value class → `long`, nombre mangled). */
    private fun colorGetters() = ColorScheme::class.java.methods
        .filter { it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType && it.name.startsWith("get") }
        .map { it.name.removePrefix("get").substringBefore('-') to it }
        .also { assertTrue("Esperaba muchos roles, hay ${it.size}", it.size >= 30) }
}
