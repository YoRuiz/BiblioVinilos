package com.bibliovinilo.domain.sort

import com.bibliovinilo.domain.sort.SortKeys.artistSortKey
import com.bibliovinilo.domain.sort.SortKeys.titleSortKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-12 / RF-07: normalización y artículos iniciales. */
class SortKeysTest {

    @Test
    fun `leading articles move to the end`() {
        assertEquals("beatles, the", artistSortKey("The Beatles"))
        assertEquals("planetas, los", artistSortKey("Los Planetas"))
        assertEquals("ronaldos, los", artistSortKey("Los Ronaldos"))
        assertEquals("ramones, los", artistSortKey("los ramones"))
        assertEquals("negresses vertes, les", artistSortKey("Les Négresses Vertes"))
        assertEquals("toten hosen, die", artistSortKey("Die Toten Hosen"))
        assertEquals("tribe called quest, a", artistSortKey("A Tribe Called Quest"))
        assertEquals("imperatrice, l'", artistSortKey("L'Impératrice"))
    }

    @Test
    fun `words that only start like an article are kept`() {
        assertEquals("theatre of tragedy", artistSortKey("Theatre of Tragedy"))
        assertEquals("abba", artistSortKey("ABBA"))
        assertEquals("lana del rey", artistSortKey("Lana Del Rey"))
        assertEquals("the", artistSortKey("The"))
    }

    @Test
    fun `accents and case are ignored`() {
        assertEquals("bjork", artistSortKey("Björk"))
        assertEquals("rosalia", artistSortKey("ROSALÍA"))
        assertEquals("nino de elche", artistSortKey("Niño de Elche"))
        assertEquals(artistSortKey("Sigur Rós"), artistSortKey("sigur ros"))
    }

    @Test
    fun `discogs disambiguation suffix is removed`() {
        assertEquals("nirvana", artistSortKey("Nirvana (2)"))
        assertEquals("nirvana", artistSortKey("Nirvana"))
    }

    @Test
    fun `various artists sort under Varios`() {
        assertEquals(SortKeys.VARIOUS, artistSortKey("Various", isVarious = true))
        assertEquals("varios", artistSortKey("Varios Artistas", isVarious = true))
    }

    @Test
    fun `title uses the same rules as the artist`() {
        assertEquals("dark side of the moon, the", titleSortKey("The Dark Side of the Moon"))
        assertEquals("leyenda del tiempo, la", titleSortKey("La Leyenda Del Tiempo"))
        assertEquals("velvet underground & nico, the", titleSortKey("The Velvet Underground & Nico"))
        assertEquals("ok computer", titleSortKey("  OK   Computer "))
    }
}
