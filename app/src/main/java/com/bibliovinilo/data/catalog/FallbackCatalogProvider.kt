package com.bibliovinilo.data.catalog

import com.bibliovinilo.data.catalog.discogs.DiscogsCatalogProvider
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzCatalogProvider
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
import com.bibliovinilo.domain.catalog.ReleaseSummary
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Discogs como catálogo principal y MusicBrainz como respaldo (RF-02, P-03):
 * - Si Discogs no encuentra nada, se pregunta a MusicBrainz.
 * - Si Discogs falla, se intenta MusicBrainz; si también falla, se propaga el error de Discogs.
 * - Si Discogs responde "nada" y MusicBrainz falla, el resultado es vacío (lleva a la búsqueda manual).
 * - La ficha se pide a la fuente de la que vino el resultado (por el formato de su id).
 */
@Singleton
class FallbackCatalogProvider internal constructor(
    private val primary: CatalogProvider,
    private val backup: CatalogProvider,
    private val isBackupId: (String) -> Boolean,
) : CatalogProvider {

    @Inject
    constructor(discogs: DiscogsCatalogProvider, musicBrainz: MusicBrainzCatalogProvider) :
        this(discogs, musicBrainz, MusicBrainzCatalogProvider::isMusicBrainzId)

    override suspend fun searchByBarcode(code: String) = withFallback { searchByBarcode(code) }

    override suspend fun searchByText(query: String, catno: String?) = withFallback { searchByText(query, catno) }

    override suspend fun getRelease(externalId: String): ReleaseDetail =
        (if (isBackupId(externalId)) backup else primary).getRelease(externalId)

    private suspend fun withFallback(search: suspend CatalogProvider.() -> List<ReleaseSummary>): List<ReleaseSummary> {
        val primaryResults = try {
            primary.search()
        } catch (primaryError: CatalogException) {
            return try {
                backup.search()
            } catch (_: CatalogException) {
                throw primaryError
            }
        }
        if (primaryResults.isNotEmpty()) return primaryResults
        return try {
            backup.search()
        } catch (_: CatalogException) {
            emptyList()
        }
    }
}
