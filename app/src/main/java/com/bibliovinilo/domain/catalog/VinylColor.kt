package com.bibliovinilo.domain.catalog

/** Acabado del vinilo para el visor 3D y la estantería (RF-10, §5). */
enum class VinylFinish { SOLID, TRANSLUCENT, MARBLED, SPLATTER, PICTURE }

/**
 * Color normalizado del vinilo.
 *
 * - [code]: valor de `release.vinyl_color`. Para colores lisos es el color ("black", "red"…);
 *   para el resto, el acabado ("clear", "marbled", "splatter", "picture"), de modo que
 *   [code] + [hex] bastan para reconstruirlo ([fromStored]).
 * - [hex]: color principal (`release.vinyl_color_hex`), `#RRGGBB`.
 * - [colors]: todos los colores reconocidos, en orden de aparición (para la etiqueta en español).
 */
data class VinylColor(
    val code: String,
    val hex: String,
    val finish: VinylFinish,
    val colors: List<NamedColor> = emptyList(),
) {
    val isDefaultBlack: Boolean get() = finish == VinylFinish.SOLID && code == BLACK.code

    companion object {
        val BLACK = VinylColor("black", "#121212", VinylFinish.SOLID)

        /** Reconstruye el color guardado en Room; sin datos, negro (RF-10). */
        fun fromStored(code: String?, hex: String?): VinylColor {
            if (code.isNullOrBlank()) return BLACK
            val finish = when (code) {
                "clear" -> VinylFinish.TRANSLUCENT
                "marbled" -> VinylFinish.MARBLED
                "splatter" -> VinylFinish.SPLATTER
                "picture" -> VinylFinish.PICTURE
                else -> VinylFinish.SOLID
            }
            return VinylColor(code, hex?.takeIf { HEX.matches(it) } ?: BLACK.hex, finish)
        }

        private val HEX = Regex("^#[0-9A-Fa-f]{6}$")
    }
}

/** Un color reconocido en el texto de Discogs. [spanish] concuerda con "vinilo" (masculino). */
data class NamedColor(val code: String, val hex: String, val spanish: String)
