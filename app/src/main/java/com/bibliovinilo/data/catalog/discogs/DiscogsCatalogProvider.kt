package com.bibliovinilo.data.catalog.discogs

import com.bibliovinilo.data.catalog.catalogCall
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.Barcodes
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseSummary
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Adaptador de Discogs, catálogo principal (plan técnico §3.1). */
@Singleton
class DiscogsCatalogProvider @Inject constructor(
    private val api: DiscogsApi,
    private val json: Json,
) : CatalogProvider {

    /** Solo ediciones en vinilo (RF-03). Un código no válido no llega a Discogs: 0 resultados (RF-02). */
    override suspend fun searchByBarcode(code: String): List<ReleaseSummary> {
        val barcode = Barcodes.normalize(code) ?: return emptyList()
        return call { api.search(barcode = barcode) }.results.map(DiscogsMapper::toSummary)
    }

    /** Texto libre (artista, título) y, opcionalmente, número de catálogo (RF-03). */
    override suspend fun searchByText(query: String, catno: String?, after: PageToken?): CatalogPage {
        val text = query.trim().ifBlank { null }
        val catalogNumber = catno?.trim()?.ifBlank { null }
        if (text == null && catalogNumber == null) return CatalogPage.EMPTY
        val page = after?.page ?: 1
        val response = call { api.search(query = text, catno = catalogNumber, page = page) }
        return CatalogPage(response.results.map(DiscogsMapper::toSummary), response.pagination?.items, nextOf(response.pagination, page))
    }

    override suspend fun getWorkEditions(workId: String, after: PageToken?): CatalogPage {
        val page = after?.page ?: 1
        val response = call { api.getMasterVersions(workId, page = page) }
        val items = response.versions.map { DiscogsMapper.toSummary(it, workId) }
        return CatalogPage(items, response.pagination?.items, nextOf(response.pagination, page))
    }

    private fun nextOf(pagination: DiscogsPagination?, page: Int): PageToken? =
        pagination?.takeIf { page < it.pages }?.let { PageToken(CatalogSourceId.DISCOGS, page + 1) }

    override suspend fun getRelease(externalId: String): ReleaseDetail {
        val raw = call { api.getRelease(externalId).use { it.string() } }
        val release = call { json.decodeFromString(DiscogsRelease.serializer(), raw) }
        val detail = DiscogsMapper.toDetail(release, raw)
        return detail.copy(originalYear = detail.masterId?.let { originalYear(it) })
    }

    /** Año del master; si no se puede obtener, la ficha se muestra igual sin él (P-03). */
    private suspend fun originalYear(masterId: String): Int? = try {
        call { api.getMaster(masterId) }.year.takeIf { it > 0 }
    } catch (_: CatalogException) {
        null
    }

    private suspend fun <T> call(block: suspend () -> T): T = catalogCall(block)
}
