package com.bibliovinilo.domain.catalog

/**
 * Textos de la ficha de una edición (RF-04) a partir de los datos del catálogo. Kotlin puro
 * para poder probarlo sin Android.
 */

/** "LP · 12\" · 33 ⅓ rpm", "2 × LP · 12\"", "7\" · 45 rpm + CD": el soporte de la edición. */
fun formatSummary(formats: List<ReleaseFormat>): String? {
    val parts = formats.map { format ->
        val words = (format.descriptions + format.name.split(" ")).map { it.trim() }
        val type = words.firstOrNull { it in RECORD_TYPES }
        val size = words.firstOrNull { SIZE.matches(it) }
        val speed = format.descriptions.firstOrNull { it.endsWith("RPM", ignoreCase = true) }
            ?.replace(Regex("RPM$", RegexOption.IGNORE_CASE), "rpm")
        val vinyl = format.name.contains("Vinyl", ignoreCase = true)
        val core = listOfNotNull(type ?: if (vinyl) "Vinilo" else format.name, size, speed)
        val quantity = format.quantity?.takeIf { it > 1 }?.let { "$it × " }.orEmpty()
        quantity + core.joinToString(" · ")
    }.filter { it.isNotBlank() }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" + ")
}

/** Número total de discos de vinilo; `null` si el catálogo no lo dice. */
fun vinylDiscCount(formats: List<ReleaseFormat>): Int? =
    formats.filter { it.name.contains("Vinyl", ignoreCase = true) }
        .mapNotNull { it.quantity }
        .takeIf { it.isNotEmpty() }
        ?.sum()

private val RECORD_TYPES = setOf("LP", "EP", "Single", "Maxi-Single", "Mini-Album", "Double LP")
private val SIZE = Regex("""\d{1,2}"""")

private val MONTHS = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)

/** "2016-08-05" → "5 de agosto de 2016"; "1973-03" o "1973-03-00" → "marzo de 1973"; "1973" → "1973". */
fun releaseDateLabel(released: String?): String? {
    val parts = released?.trim()?.split("-")?.mapNotNull { it.toIntOrNull() } ?: return null
    val year = parts.getOrNull(0)?.takeIf { it > 0 } ?: return null
    val month = parts.getOrNull(1)?.takeIf { it in 1..12 } ?: return year.toString()
    val day = parts.getOrNull(2)?.takeIf { it in 1..31 }
    val monthYear = "${MONTHS[month - 1]} de $year"
    return if (day != null) "$day de $monthYear" else monthYear
}

/**
 * Notas sin el marcado de Discogs: `[a=Artista]`, `[l=Sello]` → el nombre; enlaces a otras
 * fichas por número (`[r=123]`, `[m123]`) desaparecen; `[url=…]texto[/url]` → texto;
 * negrita/cursiva fuera. Los corchetes que son texto ("[Rectangular sticker]:") se respetan.
 */
fun cleanCatalogMarkup(notes: String?): String? {
    var text = notes?.replace("\r\n", "\n") ?: return null
    text = text.replace(Regex("""\[url=[^\]]*]([^\[]*)\[/url]""", RegexOption.IGNORE_CASE), "$1")
    text = text.replace(Regex("""\[([alg])=([^\]]+)]"""), "$2")
    text = text.replace(Regex("""\[[armlg]=?\d+]"""), "")
    text = text.replace(Regex("""\[/?[biu]]""", RegexOption.IGNORE_CASE), "")
    text = text.lines().joinToString("\n") { it.replace(Regex(" {2,}"), " ").trimEnd() }
    return text.replace(Regex("\n{3,}"), "\n\n").trim().takeIf { it.isNotEmpty() }
}

/** Identificador con su tipo ya en español, para la sección de identificadores de la ficha. */
data class IdentifierLine(val label: String, val value: String, val description: String?)

/**
 * Identificadores de la edición sin los códigos de barras (que van aparte), con las matrices
 * primero (RF-04: "identificadores de matriz") y los tipos traducidos.
 */
fun identifierLines(identifiers: List<Identifier>): List<IdentifierLine> =
    identifiers
        .filterNot { it.type.equals("Barcode", ignoreCase = true) }
        .sortedBy { if (it.type.startsWith("Matrix", ignoreCase = true)) 0 else 1 }
        .map { IdentifierLine(identifierLabel(it.type), it.value.trim(), it.description?.trim()?.ifEmpty { null }) }
        .filter { it.value.isNotEmpty() }
        .distinct()

private fun identifierLabel(type: String): String = when (type.lowercase()) {
    "matrix / runout" -> "Matriz"
    "label code" -> "Código de sello"
    "rights society" -> "Sociedad de derechos"
    "pressing plant id" -> "Planta de prensado"
    "mastering sid code" -> "SID de mastering"
    "mould sid code" -> "SID de molde"
    "price code" -> "Código de precio"
    "depósito legal" -> "Depósito legal"
    "other" -> "Otro"
    else -> type
}

/** Bloque de la lista de canciones: una cara del disco ("Cara A") o un título de sección. */
data class TrackGroup(val title: String?, val tracks: List<Track>)

/**
 * Canciones agrupadas por cara (A1, A2 → "Cara A") y respetando los títulos de sección
 * que da Discogs (`type = heading`). Sin posiciones con letra, un único bloque.
 */
fun groupTracks(tracklist: List<Track>): List<TrackGroup> {
    val groups = mutableListOf<TrackGroup>()
    var title: String? = null
    var current = mutableListOf<Track>()
    var side: String? = null
    var fromHeading = false
    fun flush() {
        if (current.isNotEmpty()) groups += TrackGroup(title, current)
        current = mutableListOf()
    }
    for (track in tracklist) {
        if (track.type == "heading") {
            flush()
            title = track.title.trim().ifEmpty { null }
            side = null
            fromHeading = true
            continue
        }
        val trackSide = SIDE.find(track.position.trim())?.groupValues?.get(1)?.uppercase()
        if (trackSide != null && trackSide != side) {
            // Un título de sección justo antes manda sobre el «Cara X» automático.
            if (!(fromHeading && current.isEmpty())) {
                flush()
                title = "Cara $trackSide"
            }
            side = trackSide
        }
        fromHeading = false
        current += track
    }
    flush()
    return groups
}

private val SIDE = Regex("""^([A-Za-z]{1,2})(?:\d|$)""")

/** Créditos agrupados por función: «Mastered By» → «Bernie Grundman, James Guthrie». */
data class CreditLine(val role: String, val names: String)

fun creditLines(credits: List<Credit>): List<CreditLine> =
    credits.filter { it.name.isNotBlank() && it.role.isNotBlank() }
        .groupBy { it.role.trim() }
        .map { (role, people) ->
            CreditLine(
                role,
                people.map { c -> c.tracks?.trim()?.takeIf { it.isNotEmpty() }?.let { "${c.name.trim()} ($it)" } ?: c.name.trim() }
                    .distinct()
                    .joinToString(", "),
            )
        }
