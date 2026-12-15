package com.bibliovinilo.domain.export

import com.bibliovinilo.domain.catalog.Barcodes

/** Disposición de las carátulas en el PDF de la Wishlist (RF-15). */
enum class PdfLayout {
    /** Todas las carátulas a la izquierda. */
    LIST,

    /** La primera a la izquierda, la siguiente a la derecha, y así. */
    ALTERNATE,
}

/** Un disco tal como sale en el PDF, ya en el orden de la Wishlist. */
data class PdfRecord(
    val title: String,
    val artist: String,
    val year: Int?,
    /** Código ya listo para imprimir (EAN-13 o EAN-8), o `null`. */
    val ean: String?,
    /** Portada guardada en el móvil; sin ella se dibuja la etiqueta genérica. */
    val coverPath: String?,
    /** Recopilatorio: el PDF pone «Varios artistas» en lugar de [artist]. */
    val isVarious: Boolean = false,
)

/** Crea el PDF de la Wishlist y lo deja guardado o listo para compartir (RF-15). */
interface WishlistPdfExporter {
    /** Lo guarda en Descargas y devuelve el nombre con el que ha quedado. */
    suspend fun save(records: List<PdfRecord>, layout: PdfLayout): String

    /** Lo deja en la caché de la app y devuelve su dirección `content://` para compartirlo. */
    suspend fun prepareShare(records: List<PdfRecord>, layout: PdfLayout): String
}

/** Reglas del PDF de la Wishlist que no dependen de Android (RF-15). */
object WishlistPdf {
    /** Discos por página A4: caben 5 filas de carátula de 110 pt con su separación. */
    const val RECORDS_PER_PAGE = 5

    /**
     * Primer código de producto válido, como EAN: un UPC-A de 12 cifras lleva un 0 delante
     * (es el mismo código en EAN-13). Se descartan los que no pasan el dígito de control.
     */
    fun ean(barcodes: List<String>): String? = barcodes.asSequence()
        .mapNotNull { Barcodes.normalize(it) }
        .firstOrNull { Barcodes.hasValidCheckDigit(it) }
        ?.let { if (it.length == UPC_A_LENGTH) "0$it" else it }

    /** Líneas de datos junto a la carátula; sin año o sin código, esa línea no sale. */
    fun lines(record: PdfRecord): List<String> = listOfNotNull(
        "${record.title} – ${record.artist}",
        record.year?.toString(),
        record.ean?.let { "EAN: $it" },
    )

    /** ¿La carátula del disco número [index] (desde 0, en toda la lista) va a la izquierda? */
    fun coverOnLeft(index: Int, layout: PdfLayout): Boolean = when (layout) {
        PdfLayout.LIST -> true
        PdfLayout.ALTERNATE -> index % 2 == 0
    }

    /** Discos de cada página, en orden. Una Wishlist vacía no da páginas. */
    fun <T> pages(records: List<T>): List<List<T>> = records.chunked(RECORDS_PER_PAGE)

    /** Nombre del archivo: `wishlist-AAAA-MM-DD.pdf`. */
    fun fileName(isoDate: String): String = "wishlist-$isoDate.pdf"

    private const val UPC_A_LENGTH = 12
}
