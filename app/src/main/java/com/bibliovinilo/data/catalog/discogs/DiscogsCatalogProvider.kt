package com.bibliovinilo.data.catalog.discogs

import com.bibliovinilo.data.catalog.catalogCall
import com.bibliovinilo.domain.catalog.Barcodes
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
    override suspend fun searchByText(query: String, catno: String?): List<ReleaseSummary> {
        val text = query.trim().ifBlank { null }
        val catalogNumber = catno?.trim()?.ifBlank { null }
        if (text == null && catalogNumber == null) return emptyList()
        return call { api.search(query = text, catno = catalogNumber) }.results.map(DiscogsMapper::toSummary)
    }

    override suspend fun getRelease(externalId: String): ReleaseDetail {
        val raw = call { api.getRelease(externalId).use { it.string() } }
        val release = call { json.decodeFromString(DiscogsRelease.serializer(), raw) }
        return DiscogsMapper.toDetail(release, raw)
    }

    private suspend fun <T> call(block: suspend () -> T): T = catalogCall(block)
}
