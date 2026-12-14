package com.bibliovinilo.domain.catalog

/**
 * Particularidades de la edición en español (RF-04, plan técnico §4): color, gramaje,
 * limitada/numerada, tipo de edición, reedición/remaster, carpeta y funda, contenido extra,
 * audio y erratas. Se guardan en `release.particularities_json` y se muestran en la ficha y,
 * las primeras, en el selector de ediciones (RF-02).
 *
 * Fuentes: `formats[].descriptions` (vocabulario cerrado de Discogs), `formats[].text` (texto
 * libre) y las notas de la edición (número de copias, encartes). El tamaño, la velocidad y el
 * número de discos son el *formato* de la edición y no se repiten aquí.
 */
fun extractParticularities(formats: List<ReleaseFormat>, notes: String?): List<String> {
    val found = mutableMapOf<Rank, String>()
    fun add(rank: Rank, label: String) {
        found.putIfAbsent(rank, label)
    }

    val descriptions = formats.flatMap { it.descriptions }.map { it.trim().lowercase() }.toSet()
    val texts = formats.mapNotNull { it.text?.trim()?.ifBlank { null } }
    val text = texts.joinToString(", ").lowercase()
    val notesText = notes.orEmpty().replace(Regex("""\s+"""), " ")

    parseVinylColor(formats).spanishLabel()?.let { add(Rank.COLOR, it) }

    (weightIn(text) ?: weightIn(notesText.lowercase()))?.let { add(Rank.WEIGHT, "$it g") }

    val copies = copiesIn(notesText) ?: copiesIn(texts.joinToString(", "))
    if ("limited edition" in descriptions || copies != null || LIMITED.containsMatchIn(text)) {
        add(Rank.LIMITED, if (copies == null) "Edición limitada" else "Edición limitada (${groupThousands(copies)} copias)")
    }
    when {
        HAND_NUMBERED.containsMatchIn(text) -> add(Rank.NUMBERED, "Numerada a mano")
        "numbered" in descriptions || Regex("""\bnumbered\b""").containsMatchIn(text) -> add(Rank.NUMBERED, "Numerada")
    }

    ANNIVERSARY.find(text)?.let { add(Rank.ANNIVERSARY, "Edición ${it.groupValues[1]}.º aniversario") }
    for ((key, rank, label) in DESCRIPTION_RULES) if (key in descriptions) add(rank, label)
    for ((regex, rank, label) in TEXT_RULES) if (regex.containsMatchIn(text)) add(rank, label)
    if (formats.any { it.name.equals("Box Set", ignoreCase = true) }) add(Rank.BOX, "Caja")
    if (INSERT_IN_NOTES.find(notesText.lowercase())?.value?.contains("foam") == false) add(Rank.INSERT, "Con encarte")
    if (POSTER.containsMatchIn(notesText.lowercase()) || POSTER.containsMatchIn(text)) add(Rank.POSTER, "Con póster")

    return found.entries.sortedBy { it.key.ordinal }.map { it.value }
}

/** Orden de presentación: lo más llamativo primero. */
private enum class Rank {
    COLOR, WEIGHT, LIMITED, NUMBERED, ANNIVERSARY, COLLECTOR, DELUXE, SPECIAL, RSD, CLUB,
    PROMO, TEST_PRESSING, WHITE_LABEL, UNOFFICIAL, REISSUE, REPRESS, REMASTERED, HALF_SPEED,
    DOUBLE_GATEFOLD, GATEFOLD, DIE_CUT, TEXTURED, EMBOSSED, LAMINATED, OBI, BOX, INSERT, POSTER,
    BOOKLET, DOWNLOAD, MONO, QUADRAPHONIC, SINGLE_SIDED, ETCHED, MISPRINT, MISPRESS,
}

private data class Rule<K>(val key: K, val rank: Rank, val label: String)

/** Descripciones de Discogs (vocabulario cerrado) → etiqueta en español. */
private val DESCRIPTION_RULES = listOf(
    Rule("deluxe edition", Rank.DELUXE, "Edición deluxe"),
    Rule("special edition", Rank.SPECIAL, "Edición especial"),
    Rule("record store day", Rank.RSD, "Record Store Day"),
    Rule("club edition", Rank.CLUB, "Edición club"),
    Rule("promo", Rank.PROMO, "Promocional"),
    Rule("test pressing", Rank.TEST_PRESSING, "Prueba de prensaje"),
    Rule("white label", Rank.WHITE_LABEL, "Etiqueta blanca"),
    Rule("unofficial release", Rank.UNOFFICIAL, "Edición no oficial"),
    Rule("reissue", Rank.REISSUE, "Reedición"),
    Rule("repress", Rank.REPRESS, "Nueva tirada"),
    Rule("remastered", Rank.REMASTERED, "Remasterizada"),
    Rule("mono", Rank.MONO, "Mono"),
    Rule("quadraphonic", Rank.QUADRAPHONIC, "Cuadrafónico"),
    Rule("single sided", Rank.SINGLE_SIDED, "Una sola cara"),
    Rule("etched", Rank.ETCHED, "Cara grabada (etched)"),
    Rule("misprint", Rank.MISPRINT, "Errata de impresión"),
    Rule("mispress", Rank.MISPRESS, "Error de prensaje"),
)

/** Texto libre de los formatos → etiqueta en español. */
private val TEXT_RULES = listOf(
    Rule(Regex("""\bcollector'?s edition\b"""), Rank.COLLECTOR, "Edición de coleccionista"),
    Rule(Regex("""\bdeluxe\b"""), Rank.DELUXE, "Edición deluxe"),
    Rule(Regex("""\bhalf[- ]speed\b"""), Rank.HALF_SPEED, "Masterizado a media velocidad"),
    Rule(Regex("""\bdouble gatefold\b"""), Rank.DOUBLE_GATEFOLD, "Carpeta doble gatefold"),
    Rule(Regex("""(?<!double )\bgatefold\b"""), Rank.GATEFOLD, "Carpeta gatefold"),
    Rule(Regex("""\bdie[- ]cut\b"""), Rank.DIE_CUT, "Funda troquelada"),
    Rule(Regex("""\btextured\b"""), Rank.TEXTURED, "Funda texturizada"),
    Rule(Regex("""\bembossed\b"""), Rank.EMBOSSED, "Funda en relieve"),
    Rule(Regex("""\blaminated\b"""), Rank.LAMINATED, "Funda laminada"),
    Rule(Regex("""\bobi\b"""), Rank.OBI, "Con obi"),
    Rule(Regex("""\bbooklet\b"""), Rank.BOOKLET, "Con libreto"),
    Rule(Regex("""\bdownload\b"""), Rank.DOWNLOAD, "Con código de descarga"),
    Rule(Regex("""\betched\b"""), Rank.ETCHED, "Cara grabada (etched)"),
)

private val WEIGHT = Regex("""\b(1[2-9]\d|2[0-2]\d)\s*-?\s*(?:g|gr|grs|gram|grams|gramos)\b""")
private val LIMITED = Regex("""\blimited\b""")
private val HAND_NUMBERED = Regex("""\bhand[- ]numbered\b""")
private val ANNIVERSARY = Regex("""\b(\d{1,3})(?:st|nd|rd|th)\s+anniversary\b""")
private val COPIES = Regex(
    """(?i)\blimited\s+(?:edition\s+)?(?:to|of)\s+(\d{1,3}(?:[.,]\d{3})*|\d+)\s+(?:[a-z-]+\s+){0,2}(?:copies|units|pressings)\b""",
)
private val INSERT_IN_NOTES = Regex("""\b(?:includes?|with)\b[^.]{0,40}?\binserts?\b""")
private val POSTER = Regex("""\bposter\b""")

private fun weightIn(text: String): Int? = WEIGHT.find(text)?.groupValues?.get(1)?.toInt()

private fun copiesIn(text: String): Long? =
    COPIES.find(text)?.groupValues?.get(1)?.filter(Char::isDigit)?.toLongOrNull()?.takeIf { it > 0 }

/** 25000 → "25.000" (sin depender de la configuración regional del dispositivo). */
internal fun groupThousands(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(".").reversed()
