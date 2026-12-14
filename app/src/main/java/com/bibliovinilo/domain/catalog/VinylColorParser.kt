package com.bibliovinilo.domain.catalog

/**
 * Texto libre de Discogs (`formats[].text`, p. ej. "Blue Translucent, 180g") → color del vinilo
 * (plan técnico §4, RF-10). Si no se reconoce ningún color, el vinilo es negro.
 *
 * Reglas, comprobadas sobre ediciones reales (fixture `particularities/discogs_editions.json`):
 * - Solo cuentan los formatos de vinilo; el texto se trocea por comas y punto y coma.
 * - Se descartan los trozos que hablan de otra cosa: "Red Label", "Orange Labels",
 *   "Textured Sleeve", "Winchester Pressing"…
 * - "Picture Disc" (descripción o texto) manda sobre todo lo demás.
 * - Acabado por prioridad: picture > salpicado > marmoleado > transparente > liso.
 */
fun parseVinylColor(formats: List<ReleaseFormat>): VinylColor {
    val vinyl = formats.filter { it.name.contains("vinyl", ignoreCase = true) }
    val pictureDisc = vinyl.any { format ->
        format.descriptions.any { it.equals("Picture Disc", ignoreCase = true) } ||
            format.text.orEmpty().contains("picture disc", ignoreCase = true)
    }
    if (pictureDisc) return VinylColor("picture", VinylColor.BLACK.hex, VinylFinish.PICTURE)
    return vinyl.firstNotNullOfOrNull { parseVinylColor(it.text) } ?: VinylColor.BLACK
}

/** Variante sobre un único texto libre; `null` si no menciona ningún color ni acabado. */
fun parseVinylColor(text: String?): VinylColor? {
    if (text.isNullOrBlank()) return null
    for (segment in text.split(',', ';')) {
        val lower = segment.lowercase().trim()
        if (lower.isEmpty() || NOT_ABOUT_THE_DISC.containsMatchIn(lower)) continue
        if ("picture disc" in lower) return VinylColor("picture", VinylColor.BLACK.hex, VinylFinish.PICTURE)

        val colors = findColors(lower)
        val translucent = colors.any { it.forcesTranslucent } || TRANSLUCENT.containsMatchIn(lower)
        val finish = when {
            SPLATTER.containsMatchIn(lower) -> VinylFinish.SPLATTER
            MARBLED.containsMatchIn(lower) -> VinylFinish.MARBLED
            translucent -> VinylFinish.TRANSLUCENT
            colors.isNotEmpty() -> VinylFinish.SOLID
            else -> continue
        }
        val named = colors.map { it.color }
        val main = named.firstOrNull()
        return when (finish) {
            VinylFinish.SOLID -> VinylColor(main?.code ?: "black", main?.hex ?: VinylColor.BLACK.hex, finish, named)
            VinylFinish.TRANSLUCENT -> VinylColor("clear", main?.hex ?: CLEAR_HEX, finish, named)
            VinylFinish.MARBLED -> VinylColor("marbled", main?.hex ?: VinylColor.BLACK.hex, finish, named)
            VinylFinish.SPLATTER -> VinylColor("splatter", main?.hex ?: VinylColor.BLACK.hex, finish, named)
            VinylFinish.PICTURE -> error("Picture disc ya resuelto")
        }
    }
    return null
}

/** Etiqueta en español para la ficha y el selector de ediciones; `null` para el negro de siempre. */
fun VinylColor.spanishLabel(): String? {
    val names = colors.map { it.spanish }.distinct()
    val list = when (names.size) {
        0 -> null
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " y " + names.last()
    }
    return when (finish) {
        VinylFinish.PICTURE -> "Picture disc"
        VinylFinish.TRANSLUCENT -> if (list == null) "Vinilo transparente" else "Vinilo $list transparente"
        VinylFinish.MARBLED -> if (list == null) "Vinilo marmoleado" else "Vinilo marmoleado ($list)"
        VinylFinish.SPLATTER -> if (list == null) "Vinilo salpicado" else "Vinilo salpicado ($list)"
        VinylFinish.SOLID -> if (isDefaultBlack) null else "Vinilo $list"
    }
}

private const val CLEAR_HEX = "#E6ECEF"

private val NOT_ABOUT_THE_DISC = Regex(
    """\b(labels?|sleeves?|covers?|jackets?|obi|press(ing)?|lacquers?|master(ing|ed)?|stamped|printed|stickers?|inserts?|inner|rim)\b""",
)
private val TRANSLUCENT = Regex("""\b(clear|transparent|translucent|translucid|clarity|crystal)\b""")
private val MARBLED = Regex("""\b(marble|marbled|marbleized|swirl|swirled)\b""")
private val SPLATTER = Regex("""\b(splatter|splattered|splatters)\b""")

private class ColorWord(val words: List<String>, val color: NamedColor, val forcesTranslucent: Boolean = false)

private class FoundColor(val color: NamedColor, val forcesTranslucent: Boolean)

private fun color(code: String, hex: String, spanish: String, vararg words: String, translucent: Boolean = false) =
    ColorWord(words.toList(), NamedColor(code, hex, spanish), translucent)

/** Palabras de color de Discogs. Los tonos compuestos van antes que el color base. */
private val COLOR_WORDS = listOf(
    color("green", "#A8D5BA", "verde botella", "coke bottle", translucent = true),
    color("light-blue", "#8EC5E8", "azul claro", "baby blue", "light blue", "sky blue", "pale blue"),
    color("dark-blue", "#1A2E5A", "azul oscuro", "dark blue", "navy blue", "navy"),
    color("seafoam", "#93E9BE", "verde espuma", "seafoam green", "seafoam", "sea foam"),
    color("mint", "#A8E6CF", "verde menta", "mint green", "mint"),
    color("dark-green", "#1F5130", "verde oscuro", "forest green", "dark green", "bottle green"),
    color("tyrian-purple", "#66023C", "púrpura", "tyrian purple"),
    color("silver", "#C0C0C8", "plateado", "metallic silver", "silver"),
    color("gold", "#C9A13B", "dorado", "metallic gold", "gold", "golden"),
    color("smoke", "#6E6E6E", "ahumado", "smoke", "smokey", "smoky", translucent = true),
    color("amber", "#E0A030", "ámbar", "amber", translucent = true),
    color("black", "#121212", "negro", "black"),
    color("white", "#F2F0EB", "blanco", "white"),
    color("red", "#C62828", "rojo", "red"),
    color("blue", "#1E5AA8", "azul", "blue"),
    color("green", "#2E8B3E", "verde", "green"),
    color("yellow", "#F2C230", "amarillo", "yellow"),
    color("orange", "#E8731C", "naranja", "orange"),
    color("pink", "#F07AAE", "rosa", "pink"),
    color("purple", "#6A3D9A", "morado", "purple", "violet"),
    color("grey", "#8A8A8A", "gris", "grey", "gray"),
    color("brown", "#6B4226", "marrón", "brown"),
    color("turquoise", "#2BB3B1", "turquesa", "turquoise", "teal", "aqua", "cyan"),
    color("magenta", "#C2185B", "magenta", "magenta", "fuchsia"),
    color("cream", "#EDE3C8", "crema", "cream", "bone", "ivory", "beige"),
    color("burgundy", "#7B1E2B", "granate", "burgundy", "maroon", "oxblood"),
    color("olive", "#6B7B2C", "verde oliva", "olive"),
    color("lavender", "#B39DDB", "lavanda", "lavender", "lilac"),
)

/** Colores en orden de aparición; cada trozo de texto solo cuenta una vez. */
private fun findColors(segment: String): List<FoundColor> {
    val taken = BooleanArray(segment.length)
    val found = mutableListOf<Pair<Int, FoundColor>>()
    for (entry in COLOR_WORDS) {
        for (word in entry.words) {
            Regex("""\b${Regex.escape(word)}\b""").findAll(segment).forEach { match ->
                if (match.range.none { taken[it] }) {
                    match.range.forEach { taken[it] = true }
                    found += match.range.first to FoundColor(entry.color, entry.forcesTranslucent)
                }
            }
        }
    }
    return found.sortedBy { it.first }.map { it.second }.distinctBy { it.color.code }
}
