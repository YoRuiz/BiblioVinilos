package com.bibliovinilo.data.db

/** Fuente de catálogo de la que se obtuvo la instantánea (plan técnico §4). */
enum class CatalogSource(val dbValue: String) {
    DISCOGS("discogs"),
    MUSICBRAINZ("musicbrainz"),
    ;

    companion object {
        fun fromDb(value: String): CatalogSource =
            entries.firstOrNull { it.dbValue == value }
                ?: error("Fuente de catálogo desconocida en BD: $value")
    }
}

/** Lista en la que está una edición: Biblioteca o Wishlist (R-03: solo una). */
enum class CollectionList(val dbValue: String) {
    LIBRARY("library"),
    WISHLIST("wishlist"),
    ;

    companion object {
        fun fromDb(value: String): CollectionList =
            entries.firstOrNull { it.dbValue == value }
                ?: error("Lista desconocida en BD: $value")
    }
}
