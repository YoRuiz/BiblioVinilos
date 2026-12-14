package com.bibliovinilo.data.catalog

import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseSummary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

/** T-22/T-32 · RF-02, RF-03, P-03: Discogs primero, MusicBrainz de respaldo. */
class FallbackCatalogProviderTest {

    private class FakeProvider(
        private val source: CatalogSourceId,
        private val results: List<ReleaseSummary> = emptyList(),
        private val error: CatalogException? = null,
    ) : CatalogProvider {
        var searches = 0
        val pagesAsked = mutableListOf<PageToken?>()
        val details = mutableListOf<String>()
        val works = mutableListOf<String>()

        override suspend fun searchByBarcode(code: String) = respond()

        override suspend fun searchByText(query: String, catno: String?, after: PageToken?): CatalogPage {
            pagesAsked += after
            val items = respond()
            return CatalogPage(items, items.size, PageToken(source, (after?.page ?: 1) + 1))
        }

        override suspend fun getWorkEditions(workId: String, after: PageToken?): CatalogPage {
            works += workId
            return CatalogPage(respond(), null, null)
        }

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

    private fun discogs(results: List<ReleaseSummary> = emptyList(), error: CatalogException? = null) =
        FakeProvider(CatalogSourceId.DISCOGS, results, error)

    private fun musicBrainz(results: List<ReleaseSummary> = emptyList(), error: CatalogException? = null) =
        FakeProvider(CatalogSourceId.MUSICBRAINZ, results, error)

    private fun fallback(primary: CatalogProvider, backup: CatalogProvider) =
        FallbackCatalogProvider(primary, backup) { it.startsWith("mb") }

    @Test
    fun `discogs results are used without asking musicbrainz`() = runTest {
        val backup = musicBrainz(mbHit)
        assertEquals(discogsHit, fallback(discogs(discogsHit), backup).searchByBarcode("5099902987613"))
        assertEquals(discogsHit, fallback(discogs(discogsHit), backup).searchByText("pink floyd").items)
        assertEquals(0, backup.searches)
    }

    @Test
    fun `no results in discogs falls back to musicbrainz`() = runTest {
        assertEquals(mbHit, fallback(discogs(), musicBrainz(mbHit)).searchByBarcode("5099902987613"))
        assertEquals(mbHit, fallback(discogs(), musicBrainz(mbHit)).searchByText("pink floyd").items)
    }

    @Test
    fun `a failing discogs falls back to musicbrainz`() = runTest {
        val primary = discogs(error = CatalogException.Server(502))
        assertEquals(mbHit, fallback(primary, musicBrainz(mbHit)).searchByBarcode("5099902987613"))
    }

    @Test
    fun `if both fail the discogs error is reported`() = runTest {
        val primaryError = CatalogException.Unauthorized()
        try {
            fallback(discogs(error = primaryError), musicBrainz(error = CatalogException.RateLimited()))
                .searchByBarcode("5099902987613")
            fail("Esperaba el error de Discogs")
        } catch (e: CatalogException) {
            assertSame(primaryError, e)
        }
    }

    @Test
    fun `discogs says nothing and musicbrainz fails means no results (manual search)`() = runTest {
        val provider = fallback(discogs(), musicBrainz(error = CatalogException.RateLimited()))
        assertEquals(emptyList<ReleaseSummary>(), provider.searchByBarcode("5099902987613"))
        assertEquals(CatalogPage.EMPTY, provider.searchByText("pink floyd"))
    }

    @Test
    fun `next pages go to the source that answered the first one`() = runTest {
        val primary = discogs()
        val backup = musicBrainz(mbHit)
        val provider = fallback(primary, backup)

        val first = provider.searchByText("rareza")
        assertEquals(PageToken(CatalogSourceId.MUSICBRAINZ, 2), first.next)
        provider.searchByText("rareza", after = first.next)

        assertEquals(listOf<PageToken?>(null), primary.pagesAsked)
        assertEquals(listOf(null, PageToken(CatalogSourceId.MUSICBRAINZ, 2)), backup.pagesAsked)
    }

    @Test
    fun `work editions and details go to the source of the id`() = runTest {
        val primary = discogs()
        val backup = musicBrainz()
        val provider = fallback(primary, backup)
        runCatching { provider.getRelease("9287809") }
        runCatching { provider.getRelease("mb-123") }
        provider.getWorkEditions("10362")
        provider.getWorkEditions("mb-group")
        assertEquals(listOf("9287809"), primary.details)
        assertEquals(listOf("mb-123"), backup.details)
        assertEquals(listOf("10362"), primary.works)
        assertEquals(listOf("mb-group"), backup.works)
    }
}
