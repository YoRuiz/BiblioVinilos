package com.bibliovinilo.domain

import kotlinx.coroutines.flow.StateFlow

/** Estado del token de Discogs de quien usa la app (RF-14, ADR-006). */
enum class TokenStatus {
    /** Primer uso, o no se ha podido descifrar el guardado: hay que pedirlo. */
    MISSING,

    /** Guardado y aceptado por Discogs la última vez que se comprobó. */
    VALID,

    /** Discogs lo ha rechazado (401): la colección sigue disponible y Buscar pide otro. */
    REJECTED,
}

/** Token de Discogs guardado en el dispositivo. Nunca se registra ni se muestra. */
interface DiscogsTokenStore {
    val status: StateFlow<TokenStatus>

    /** El token guardado, o `null`. Síncrono: lo usa el interceptor de OkHttp en cada petición. */
    fun current(): String?

    /** Guarda un token ya comprobado con Discogs. */
    suspend fun save(token: String)

    /** Discogs ha respondido 401 a una petición hecha con [token]. */
    fun markRejected(token: String)
}
