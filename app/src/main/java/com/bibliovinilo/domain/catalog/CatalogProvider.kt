package com.bibliovinilo.domain.catalog

/**
 * Puerto de catálogo (plan técnico §2). La UI y los repositorios solo conocen esta interfaz;
 * Discogs (T-21) y MusicBrainz (T-22) son adaptadores.
 *
 * Todas las funciones lanzan [CatalogException] si la fuente falla, para degradar con
 * elegancia (P-03).
 */
interface CatalogProvider {
    suspend fun searchByBarcode(code: String): List<ReleaseSummary>
    suspend fun searchByText(query: String, catno: String? = null): List<ReleaseSummary>
    suspend fun getRelease(externalId: String): ReleaseDetail
}

sealed class CatalogException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** Sin conexión o tiempo de espera agotado. */
    class Network(cause: Throwable) : CatalogException("Sin conexión con el catálogo", cause)

    /** Límite de peticiones superado incluso tras los reintentos (RNF-05). */
    class RateLimited : CatalogException("Demasiadas peticiones al catálogo")

    /** Token ausente, caducado o revocado. */
    class Unauthorized : CatalogException("El catálogo rechaza la autenticación")

    class NotFound : CatalogException("La edición no existe en el catálogo")

    class Server(val code: Int) : CatalogException("Error del catálogo (HTTP $code)")

    class InvalidResponse(cause: Throwable) : CatalogException("Respuesta del catálogo no válida", cause)
}
