package com.bibliovinilo.data.catalog

import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseSummary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

/** T-22 / RF-02 / P-03: Discogs primero, MusicBrainz de respaldo. */
class FallbackCatalogProviderTest {

    private class FakeProvider(
        private val results: List<ReleaseSummary> = emptyList(),
        private val error: CatalogException? = null,
    ) : CatalogProvider {
        var searches = 0
        val details = mutableListOf<String>()

        override suspend fun searchByBarcode(code: String) = respond()
        override suspend fun searchByText(query: String, catno: String?) = respond()
        override suspend fun getRelease(externalId: String): ReleaseDetail {
            details += externalId
            throw CatalogException.NotFound() // el contenido no importa aquí
        }

        private fun respond(): List<ReleaseSummary> {
            searches++
            error?.let { throw it }
            return results
        }
    }

    private fun summary(id: String, source: CatalogSourceId) = ReleaseSummary(
        source, id, null, "Artista", "Título", null, null, null, null, emptyList(), null, null,
    )

    private val discogsHit = listOf(summary("1", CatalogSourceId.DISCOGS))
    private val mbHit = listOf(summary("mb", CatalogSourceId.MUSICBRAINZ))

    private fun fallback(primary: CatalogProvider, backup: CatalogProvider) =
        FallbackCatalogProvider(primary, backup) { it.startsWith("mb") }

    @Test
    fun `discogs results are used without asking musicbrainz`() = runTest {
        val backup = FakeProvider(mbHit)
        assertEquals(discogsHit, fallback(FakeProvider(discogsHit), backup).searchByBarcode("5099902987613"))
        assertEquals(0, backup.searches)
    }

    @Test
    fun `no results in discogs falls back to musicbrainz`() = runTest {
        assertEquals(mbHit, fallback(FakeProvider(), FakeProvider(mbHit)).searchByBarcode("5099902987613"))
        assertEquals(mbHit, fallback(FakeProvider(), FakeProvider(mbHit)).searchByText("pink floyd"))
    }

    @Test
    fun `a failing discogs falls back to musicbrainz`() = runTest {
        val primary = FakeProvider(error = CatalogException.Server(502))
        assertEquals(mbHit, fallback(primary, FakeProvider(mbHit)).searchByBarcode("5099902987613"))
    }

    @Test
    fun `if both fail the discogs error is reported`() = runTest {
        val primaryError = CatalogException.Unauthorized()
        try {
            fallback(FakeProvider(error = primaryError), FakeProvider(error = CatalogException.RateLimited()))
                .searchByBarcode("5099902987613")
            fail("Esperaba el error de Discogs")
        } catch (e: CatalogException) {
            assertSame(primaryError, e)
        }
    }

    @Test
    fun `discogs says nothing and musicbrainz fails means no results (manual search)`() = runTest {
        val results = fallback(FakeProvider(), FakeProvider(error = CatalogException.RateLimited()))
            .searchByBarcode("5099902987613")
        assertEquals(emptyList<ReleaseSummary>(), results)
    }

    @Test
    fun `release detail is requested from the source of the id`() = runTest {
        val primary = FakeProvider()
        val backup = FakeProvider()
        val provider = fallback(primary, backup)
        runCatching { provider.getRelease("9287809") }
        runCatching { provider.getRelease("mb-123") }
        assertEquals(listOf("9287809"), primary.details)
        assertEquals(listOf("mb-123"), backup.details)
    }
}
