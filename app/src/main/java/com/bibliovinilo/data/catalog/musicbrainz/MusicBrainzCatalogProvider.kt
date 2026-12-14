package com.bibliovinilo.data.catalog.musicbrainz

import com.bibliovinilo.data.catalog.catalogCall
import com.bibliovinilo.domain.catalog.Barcodes
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseSummary
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/** Adaptador de MusicBrainz + Cover Art Archive, catálogo de respaldo (RF-02, plan técnico §3.2). */
@Singleton
class MusicBrainzCatalogProvider @Inject constructor(
    private val api: MusicBrainzApi,
    private val coverArt: CoverArtArchiveApi,
    private val json: Json,
) : CatalogProvider {

    override suspend fun searchByBarcode(code: String): List<ReleaseSummary> {
        val barcode = Barcodes.normalize(code) ?: return emptyList()
        val releases = catalogCall { api.searchReleases(MusicBrainzQueries.barcode(barcode)) }.releases
        // Defensa: solo ediciones cuyo código coincide (UPC-A y EAN-13 difieren en un 0 inicial).
        return releases
            .filter { it.barcode?.filter(Char::isDigit)?.trimStart('0') == barcode.trimStart('0') }
            .map(MusicBrainzMapper::toSummary)
    }

    override suspend fun searchByText(query: String, catno: String?, after: PageToken?): CatalogPage {
        if (query.isBlank() && catno.isNullOrBlank()) return CatalogPage.EMPTY
        val page = after?.page ?: 1
        val size = MusicBrainzApi.SEARCH_PAGE_SIZE
        val response = catalogCall { api.searchReleases(MusicBrainzQueries.text(query, catno), offset = (page - 1) * size) }
        val next = PageToken(CatalogSourceId.MUSICBRAINZ, page + 1).takeIf { page * size < response.count }
        return CatalogPage(response.releases.map(MusicBrainzMapper::toSummary), response.count, next)
    }

    /**
     * Ediciones de un release group. MusicBrainz no filtra por formato al explorar: se piden
     * todas y se quedan las de vinilo, así que una página puede traer menos de [MusicBrainzApi.BROWSE_PAGE_SIZE].
     * El total es el de ediciones en cualquier formato y por eso no se informa.
     */
    override suspend fun getWorkEditions(workId: String, after: PageToken?): CatalogPage {
        val page = after?.page ?: 1
        val size = MusicBrainzApi.BROWSE_PAGE_SIZE
        val response = catalogCall { api.browseReleases(workId, offset = (page - 1) * size) }
        val vinyl = response.releases.filter { release -> release.media.any { it.format.orEmpty().contains("Vinyl", ignoreCase = true) } }
        val next = PageToken(CatalogSourceId.MUSICBRAINZ, page + 1).takeIf { page * size < response.releaseCount }
        return CatalogPage(vinyl.map(MusicBrainzMapper::toSummary), null, next)
    }

    override suspend fun getRelease(externalId: String): ReleaseDetail {
        val raw = catalogCall { api.getRelease(externalId).use { it.string() } }
        val release = catalogCall { json.decodeFromString(MbRelease.serializer(), raw) }
        return MusicBrainzMapper.toDetail(release, coverImages(externalId), raw)
    }

    /** Sin portadas (404) o con Cover Art Archive caído, la ficha sale igualmente (P-03). */
    private suspend fun coverImages(mbid: String) = try {
        catalogCall { coverArt.getImages(mbid) }.images
    } catch (e: CancellationException) {
        throw e
    } catch (e: CatalogException) {
        emptyList()
    }

    companion object {
        private val MBID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        /** Los ids de MusicBrainz son UUID; los de Discogs, números. */
        fun isMusicBrainzId(externalId: String) = MBID.matches(externalId)
    }
}
