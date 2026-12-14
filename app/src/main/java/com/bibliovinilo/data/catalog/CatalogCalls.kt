package com.bibliovinilo.data.catalog

import com.bibliovinilo.domain.catalog.CatalogException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Ejecuta una llamada a un catálogo y traduce los fallos de red y HTTP a [CatalogException]
 * (P-03). La cancelación de corrutinas se propaga sin tocar.
 */
internal suspend fun <T> catalogCall(block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    throw when (e.code()) {
        401, 403 -> CatalogException.Unauthorized()
        404 -> CatalogException.NotFound()
        // 503: MusicBrainz al superar su límite o saturado, tras los reintentos (RNF-05).
        429, 503 -> CatalogException.RateLimited()
        else -> CatalogException.Server(e.code())
    }
} catch (e: SerializationException) {
    throw CatalogException.InvalidResponse(e)
} catch (e: IllegalArgumentException) {
    // kotlinx.serialization también lanza IllegalArgumentException ante JSON inesperado.
    throw CatalogException.InvalidResponse(e)
} catch (e: IOException) {
    throw CatalogException.Network(e)
}
