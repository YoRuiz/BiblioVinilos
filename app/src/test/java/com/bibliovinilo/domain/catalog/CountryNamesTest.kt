package com.bibliovinilo.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-40 / RF-04: el país de la edición en español, venga de Discogs o de MusicBrainz. */
class CountryNamesTest {

    @Test
    fun `discogs names are translated`() {
        assertEquals("Reino Unido", countryLabel("UK"))
        assertEquals("Estados Unidos", countryLabel("US"))
        assertEquals("Alemania", countryLabel("Germany"))
        assertEquals("Japón", countryLabel("Japan"))
        assertEquals("Europa", countryLabel("Europe"))
        assertEquals("Alemania Occidental", countryLabel("West Germany"))
    }

    @Test
    fun `musicbrainz iso codes are translated`() {
        assertEquals("Reino Unido", countryLabel("GB"))
        assertEquals("España", countryLabel("ES"))
        assertEquals("Europa", countryLabel("XE"))
        assertEquals("Mundial", countryLabel("XW"))
    }

    @Test
    fun `compound regions are translated piece by piece`() {
        assertEquals("Estados Unidos y Canadá", countryLabel("USA & Canada"))
        assertEquals("Reino Unido y Europa", countryLabel("UK & Europe"))
        assertEquals("Reino Unido, Europa y Estados Unidos", countryLabel("UK, Europe & US"))
    }

    @Test
    fun `unknown values are shown as they come`() {
        assertEquals("Atlantis", countryLabel("Atlantis"))
        assertEquals("UK & Atlantis", countryLabel("UK & Atlantis"))
        assertNull(countryLabel(null))
        assertNull(countryLabel("  "))
    }
}
