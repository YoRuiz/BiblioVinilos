package com.bibliovinilo.data.catalog

import com.bibliovinilo.data.catalog.discogs.DiscogsCatalogProvider
import com.bibliovinilo.data.catalog.musicbrainz.MusicBrainzCatalogProvider
import com.bibliovinilo.domain.catalog.CatalogException
import com.bibliovinilo.domain.catalog.CatalogPage
import com.bibliovinilo.domain.catalog.CatalogSourceId
import com.bibliovinilo.domain.catalog.PageToken
import com.bibliovinilo.domain.catalog.CatalogProvider
import com.bibliovinilo.domain.catalog.ReleaseDetail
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

    override suspend fun searchByBarcode(code: String) =
        withFallback(isEmpty = { it.isEmpty() }) { searchByBarcode(code) }

    /** Primera página con respaldo; las siguientes, a la fuente que respondió la primera. */
    override suspend fun searchByText(query: String, catno: String?, after: PageToken?): CatalogPage =
        if (after != null) {
            sourceOf(after).searchByText(query, catno, after)
        } else {
            withFallback(isEmpty = { it.items.isEmpty() }, empty = CatalogPage.EMPTY) { searchByText(query, catno) }
        }

    /** La obra pertenece a un catálogo concreto: se le pregunta a él (por el formato de su id). */
    override suspend fun getWorkEditions(workId: String, after: PageToken?): CatalogPage =
        (if (isBackupId(workId)) backup else primary).getWorkEditions(workId, after)

    override suspend fun getRelease(externalId: String): ReleaseDetail =
        (if (isBackupId(externalId)) backup else primary).getRelease(externalId)

    private fun sourceOf(token: PageToken) = if (token.source == CatalogSourceId.MUSICBRAINZ) backup else primary

    private suspend fun <T> withFallback(
        isEmpty: (T) -> Boolean,
        empty: T? = null,
        search: suspend CatalogProvider.() -> T,
    ): T {
        val primaryResults = try {
            primary.search()
        } catch (primaryError: CatalogException) {
            return try {
                backup.search()
            } catch (_: CatalogException) {
                throw primaryError
            }
        }
        if (!isEmpty(primaryResults)) return primaryResults
        return try {
            backup.search()
        } catch (_: CatalogException) {
            empty ?: primaryResults
        }
    }
}
