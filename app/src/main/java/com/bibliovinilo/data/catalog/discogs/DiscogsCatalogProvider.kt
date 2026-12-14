package com.bibliovinilo.data.catalog.discogs

import com.bibliovinilo.domain.catalog.Barcodes
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseSummary
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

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
        val release = try {
            json.decodeFromString(DiscogsRelease.serializer(), raw)
        } catch (e: SerializationException) {
            throw CatalogException.InvalidResponse(e)
        } catch (e: IllegalArgumentException) {
            throw CatalogException.InvalidResponse(e)
        }
        return DiscogsMapper.toDetail(release, raw)
    }

    /** Traduce los fallos de red y HTTP a [CatalogException] (P-03). */
    private suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        throw when (e.code()) {
            401, 403 -> CatalogException.Unauthorized()
            404 -> CatalogException.NotFound()
            429 -> CatalogException.RateLimited()
            else -> CatalogException.Server(e.code())
        }
    } catch (e: SerializationException) {
        throw CatalogException.InvalidResponse(e)
    } catch (e: IOException) {
        throw CatalogException.Network(e)
    }
}
