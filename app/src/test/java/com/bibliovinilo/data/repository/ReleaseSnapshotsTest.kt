package com.bibliovinilo.data.repository

import com.bibliovinilo.data.catalog.discogs.DiscogsMapper
import com.bibliovinilo.data.catalog.discogs.DiscogsRelease
import com.bibliovinilo.data.db.CatalogSource
import com.bibliovinilo.di.CatalogModule
import com.bibliovinilo.domain.catalog.ReleaseDetail
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-41 / RF-05: la instantánea guarda todos los datos de la ficha (P-04). */
class ReleaseSnapshotsTest {

    private val json = CatalogModule.provideJson()

    private val detail: ReleaseDetail by lazy {
        val raw = requireNotNull(javaClass.classLoader?.getResource("discogs/release_9287809.json")).readText()
        DiscogsMapper.toDetail(json.decodeFromString(DiscogsRelease.serializer(), raw), raw).copy(originalYear = 1973)
    }

    @Test
    fun `the snapshot keeps every section of the record sheet`() {
        val snapshot = detail.toSnapshot(json, fetchedAt = 1_000L)

        assertEquals("", snapshot.id)
        assertEquals(CatalogSource.DISCOGS, snapshot.source)
        assertEquals("9287809", snapshot.externalId)
        assertEquals("10362", snapshot.masterId)
        assertEquals("Pink Floyd", snapshot.artistDisplay)
        assertEquals("pink floyd", snapshot.artistSort)
        assertEquals(2016, snapshot.year)
        assertEquals(1973, snapshot.originalYear)
        assertEquals("Europe", snapshot.country)
        assertTrue(snapshot.titleSort.startsWith("dark side of the moon"))
        assertEquals("black", snapshot.vinylColor)
        assertEquals(1_000L, snapshot.fetchedAt)
        assertEquals(detail.rawJson, snapshot.rawJson)
        assertNull(snapshot.coverLocalPath)

        val labels = json.decodeFromString(ListSerializer(StoredLabel.serializer()), snapshot.labelsJson.orEmpty())
        assertEquals(StoredLabel("Pink Floyd Records", "PFRLP8"), labels.first())
        val strings = ListSerializer(String.serializer())
        assertEquals(listOf("5099902987613"), json.decodeFromString(strings, snapshot.barcodesJson.orEmpty()))
        assertTrue("180 g" in json.decodeFromString(strings, snapshot.particularitiesJson.orEmpty()))
        assertEquals(listOf("Rock"), json.decodeFromString(strings, snapshot.genresJson.orEmpty()))
        val tracks = json.decodeFromString(ListSerializer(StoredTrack.serializer()), snapshot.tracklistJson.orEmpty())
        assertEquals(StoredTrack("A1", "Speak To Me", "1:25"), tracks.first())
        assertEquals(19, json.decodeFromString(ListSerializer(StoredCredit.serializer()), snapshot.creditsJson.orEmpty()).size)
        val formats = json.decodeFromString(ListSerializer(StoredFormat.serializer()), snapshot.formatJson.orEmpty())
        assertEquals("180g, Gatefold", formats.single().text)
        val images = json.decodeFromString(ListSerializer(StoredImage.serializer()), snapshot.imagesJson.orEmpty())
        assertEquals(detail.images.size, images.size)
    }

    @Test
    fun `the cover is the primary image or else the first`() {
        assertEquals(detail.images.first { it.type == "primary" }.url, detail.coverUrl())
        val secondaryOnly = detail.copy(images = detail.images.filter { it.type != "primary" })
        assertEquals(secondaryOnly.images.first().url, secondaryOnly.coverUrl())
        assertNull(detail.copy(images = emptyList()).coverUrl())
    }
}
