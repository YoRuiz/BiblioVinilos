package com.bibliovinilo.ui.search

import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseFormat
import com.bibliovinilo.domain.catalog.ReleaseSummary

internal fun edition(id: String, master: String? = "10362") = ReleaseSummary(
    CatalogSourceId.DISCOGS, id, master, "Pink Floyd", "The Dark Side Of The Moon", 1973, "UK",
    "Harvest", "SHVL 804", listOf(ReleaseFormat("Vinyl", 1, null, listOf("LP"))), null, null,
)

/** Catálogo simulado con páginas programables para búsquedas de texto y ediciones de obra. */
internal class PagedFakeCatalog : CatalogProvider {
    /** Páginas por número (1, 2…); un error en la posición hace fallar esa página. */
    val pages = mutableMapOf<Int, Result<List<ReleaseSummary>>>()
    var totalPages = 1
    var total: Int? = null
    val textCalls = mutableListOf<Triple<String, String?, PageToken?>>()
    val workCalls = mutableListOf<Pair<String, PageToken?>>()

    private fun page(after: PageToken?): CatalogPage {
        val n = after?.page ?: 1
        val items = pages[n]?.getOrThrow() ?: emptyList()
        val next = PageToken(CatalogSourceId.DISCOGS, n + 1).takeIf { n < totalPages }
        return CatalogPage(items, total, next)
    }

    override suspend fun searchByBarcode(code: String) = emptyList<ReleaseSummary>()

    override suspend fun searchByText(query: String, catno: String?, after: PageToken?): CatalogPage {
        textCalls += Triple(query, catno, after)
        return page(after)
    }

    override suspend fun getWorkEditions(workId: String, after: PageToken?): CatalogPage {
        workCalls += workId to after
        return page(after)
    }

    override suspend fun getRelease(externalId: String): ReleaseDetail = throw CatalogException.NotFound()
}
