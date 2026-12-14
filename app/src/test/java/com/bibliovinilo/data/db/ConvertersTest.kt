package com.bibliovinilo.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-10: los valores guardados en BD son los del plan técnico §4 y no dependen del nombre en Kotlin. */
class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `sources are stored with plan values`() {
        assertEquals("discogs", converters.sourceToDb(CatalogSource.DISCOGS))
        assertEquals("musicbrainz", converters.sourceToDb(CatalogSource.MUSICBRAINZ))
        CatalogSource.entries.forEach { assertEquals(it, converters.sourceFromDb(converters.sourceToDb(it))) }
    }

    @Test
    fun `lists are stored with plan values`() {
        assertEquals("library", converters.listToDb(CollectionList.LIBRARY))
        assertEquals("wishlist", converters.listToDb(CollectionList.WISHLIST))
        CollectionList.entries.forEach { assertEquals(it, converters.listFromDb(converters.listToDb(it))) }
    }

    @Test(expected = IllegalStateException::class)
    fun `unknown list value fails loudly instead of guessing`() {
        converters.listFromDb("estanteria")
    }
}
