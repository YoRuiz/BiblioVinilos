package com.bibliovinilo.domain.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * T-23 / RF-04 / RF-10: particularidades y color sobre 22 ediciones reales de Discogs
 * (`particularities/discogs_editions.json`, grabado el 2026-12-14).
 */
class ParticularitiesTest {

    private data class Edition(val id: Int, val formats: List<ReleaseFormat>, val notes: String?)

    private val editions: Map<Int, Edition> by lazy {
        val text = requireNotNull(javaClass.classLoader?.getResource("particularities/discogs_editions.json")).readText()
        Json.parseToJsonElement(text).jsonObject.getValue("editions").jsonArray.associate { element ->
            val obj = element.jsonObject
            val id = obj.getValue("id").jsonPrimitive.int
            id to Edition(
                id = id,
                formats = obj.getValue("formats").jsonArray.map { it.jsonObject.toFormat() },
                notes = obj["notes"]?.jsonPrimitive?.contentOrNull,
            )
        }
    }

    private fun JsonObject.toFormat() = ReleaseFormat(
        name = getValue("name").jsonPrimitive.content,
        quantity = this["qty"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 1,
        text = this["text"]?.jsonPrimitive?.contentOrNull,
        descriptions = this["descriptions"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
    )

    private fun check(id: Int, code: String, finish: VinylFinish, vararg particularities: String) {
        val edition = editions.getValue(id)
        val color = parseVinylColor(edition.formats)
        assertEquals("color de $id", code, color.code)
        assertEquals("acabado de $id", finish, color.finish)
        assertEquals("particularidades de $id", particularities.toList(), extractParticularities(edition.formats, edition.notes))
    }

    @Test
    fun `all real editions are covered`() = assertEquals(22, editions.size)

    // --- Color (RF-10) ---

    @Test
    fun `clear 180 g 50th anniversary collector's edition`() = check(
        30443351, "clear", VinylFinish.TRANSLUCENT,
        "Vinilo transparente", "180 g", "Edición 50.º aniversario", "Edición de coleccionista",
        "Reedición", "Nueva tirada", "Remasterizada", "Una sola cara",
    )

    @Test
    fun `white vinyl written as White slash CBS`() = check(
        2026563, "white", VinylFinish.SOLID,
        "Vinilo blanco", "Edición limitada", "Reedición", "Nueva tirada",
    )

    @Test
    fun `label colours are not vinyl colours`() {
        check(444094, "black", VinylFinish.SOLID) // "Red Label"
        check(2078440, "black", VinylFinish.SOLID, "Reedición") // "Winchester Pressing, Orange Labels"
    }

    @Test
    fun `seafoam green record store day`() = check(
        2240084, "seafoam", VinylFinish.SOLID,
        "Vinilo verde espuma", "Edición limitada", "Record Store Day",
    )

    @Test
    fun `picture disc wins over the clear rim`() = check(
        554328, "picture", VinylFinish.PICTURE,
        "Picture disc", "Edición limitada",
    )

    @Test
    fun `coke bottle clear is translucent green`() {
        check(4798337, "clear", VinylFinish.TRANSLUCENT, "Vinilo verde botella transparente")
        assertEquals("#A8D5BA", parseVinylColor(editions.getValue(4798337).formats).hex)
    }

    @Test
    fun `blue test pressing`() = check(11196934, "blue", VinylFinish.SOLID, "Vinilo azul", "Prueba de prensaje")

    @Test
    fun `black with white splatter`() = check(
        11395291, "splatter", VinylFinish.SPLATTER,
        "Vinilo salpicado (negro y blanco)", "Edición limitada",
    )

    @Test
    fun `clear mispress`() = check(
        11395448, "clear", VinylFinish.TRANSLUCENT,
        "Vinilo transparente", "Edición limitada", "Error de prensaje",
    )

    @Test
    fun `green and yellow swirl is marbled`() = check(
        14152080, "marbled", VinylFinish.MARBLED,
        "Vinilo marmoleado (verde y amarillo)", "Promocional", "Edición no oficial",
    )

    @Test
    fun `black vinyl is not a particularity but the 180 g of another format is`() = check(
        20835166, "black", VinylFinish.SOLID,
        "180 g", "Edición limitada", "Edición deluxe",
    )

    @Test
    fun `three-colour splatter keeps every colour`() {
        check(
            3196247, "splatter", VinylFinish.SPLATTER,
            "Vinilo salpicado (púrpura, azul y rojo)", "Edición no oficial", "Reedición",
        )
        assertEquals("#66023C", parseVinylColor(editions.getValue(3196247).formats).hex)
    }

    @Test
    fun `metallic silver with obi`() = check(
        32702064, "silver", VinylFinish.SOLID,
        "Vinilo plateado", "Edición limitada", "Reedición", "Con obi",
    )

    @Test
    fun `splatter on clear with copies and insert from the notes`() = check(
        37010967, "splatter", VinylFinish.SPLATTER,
        "Vinilo salpicado (azul y blanco)", "Edición limitada (2.500 copias)", "Reedición", "Nueva tirada", "Con encarte",
    )

    @Test
    fun `red and black marble`() = check(
        38873442, "marbled", VinylFinish.MARBLED,
        "Vinilo marmoleado (rojo y negro)", "Reedición",
    )

    @Test
    fun `blue translucent 180 g die-cut mono`() = check(
        8000736, "clear", VinylFinish.TRANSLUCENT,
        "Vinilo azul transparente", "180 g", "Edición limitada", "Edición no oficial", "Reedición",
        "Funda troquelada", "Mono",
    )

    // --- Particularidades (RF-04) ---

    @Test
    fun `180 g numbered limited reissue`() = check(
        1183689, "black", VinylFinish.SOLID,
        "180 g", "Edición limitada", "Numerada", "Reedición",
    )

    @Test
    fun `deluxe double gatefold with misprint`() = check(
        6437441, "black", VinylFinish.SOLID,
        "180 g", "Edición deluxe", "Remasterizada", "Carpeta doble gatefold", "Errata de impresión",
    )

    @Test
    fun `half-speed mastered gatefold`() = check(
        2367935, "black", VinylFinish.SOLID,
        "Masterizado a media velocidad", "Carpeta gatefold",
    )

    @Test
    fun `clarity vinyl 200 g with 25000 numbered copies in a box`() = check(
        18884065, "clear", VinylFinish.TRANSLUCENT,
        "Vinilo transparente", "200 g", "Edición limitada (25.000 copias)", "Numerada", "Edición deluxe",
        "Reedición", "Nueva tirada", "Remasterizada", "Caja",
    )

    @Test
    fun `hand-numbered box and foam inserts are not an insert`() = check(
        16433790, "black", VinylFinish.SOLID,
        "180 g", "Edición limitada", "Numerada a mano", "Edición especial", "Reedición", "Nueva tirada",
        "Remasterizada", "Caja",
    )

    // --- Casos sueltos ---

    @Test
    fun `no information means black vinyl and no particularities`() {
        assertEquals(VinylColor.BLACK, parseVinylColor(emptyList()))
        assertEquals(emptyList<String>(), extractParticularities(emptyList(), null))
        assertEquals(null, VinylColor.BLACK.spanishLabel())
    }

    @Test
    fun `musicbrainz formats only carry the size`() {
        val formats = listOf(ReleaseFormat("12\" Vinyl", 2, null, emptyList()))
        assertEquals(VinylColor.BLACK, parseVinylColor(formats))
        assertEquals(emptyList<String>(), extractParticularities(formats, null))
    }

    @Test
    fun `colour of a CD in the same release is ignored`() {
        val formats = listOf(
            ReleaseFormat("Vinyl", 1, "Gatefold", listOf("LP")),
            ReleaseFormat("CD", 1, "Red", listOf("Album")),
        )
        assertEquals(VinylColor.BLACK, parseVinylColor(formats))
    }

    @Test
    fun `stored colour is rebuilt from code and hex`() {
        val original = parseVinylColor("Blue Translucent, 180g")
        val stored = VinylColor.fromStored(original?.code, original?.hex)
        assertEquals(VinylFinish.TRANSLUCENT, stored.finish)
        assertEquals("#1E5AA8", stored.hex)
        assertEquals(VinylColor.BLACK, VinylColor.fromStored(null, null))
        assertEquals(VinylFinish.PICTURE, VinylColor.fromStored("picture", "#121212").finish)
    }

    @Test
    fun `weights are recognised in their many spellings`() {
        for (text in listOf("180g", "180 Gram", "180 gram", "180gr", "180 Grams", "180g.", "180-Gram")) {
            val formats = listOf(ReleaseFormat("Vinyl", 1, text, emptyList()))
            assertEquals(text, listOf("180 g"), extractParticularities(formats, null))
        }
        assertEquals(listOf("200 g"), extractParticularities(listOf(ReleaseFormat("Vinyl", 1, "RTI Pressing, 200-Gram", emptyList())), null))
    }

    @Test
    fun `thousands are grouped with a dot`() {
        assertEquals("500", groupThousands(500))
        assertEquals("2.500", groupThousands(2_500))
        assertEquals("1.000.000", groupThousands(1_000_000))
    }
}
