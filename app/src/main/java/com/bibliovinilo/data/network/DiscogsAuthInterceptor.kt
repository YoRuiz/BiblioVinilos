package com.bibliovinilo.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Autentica las peticiones a la API de Discogs con el token de quien usa la app
 * (plan técnico §3.1 y §3.4, ADR-006).
 *
 * - El token va en la cabecera `Authorization`, nunca en la URL (CLAUDE.md, P-08).
 * - Solo se envía al host de la API: MusicBrainz, Cover Art Archive o los servidores
 *   de imágenes nunca lo reciben.
 * - Sin token guardado la petición sale sin autenticar (y Discogs la rechazará).
 * - Una petición que ya trae su propia cabecera (comprobar un token nuevo) no se toca.
 * - Si Discogs responde 401 al token guardado, se avisa con [onRejected].
 */
class DiscogsAuthInterceptor(
    private val token: () -> String?,
    private val apiHost: String = DISCOGS_API_HOST,
    private val onRejected: (String) -> Unit = {},
) : Interceptor {

    /** Token fijo (tests en vivo y de red). */
    constructor(token: String, apiHost: String = DISCOGS_API_HOST) : this({ token }, apiHost)

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val current = token()
        if (current.isNullOrBlank() ||
            !request.url.host.equals(apiHost, ignoreCase = true) ||
            request.header(AUTHORIZATION) != null
        ) {
            return chain.proceed(request)
        }
        val response = chain.proceed(request.newBuilder().header(AUTHORIZATION, "Discogs token=$current").build())
        if (response.code == HTTP_UNAUTHORIZED) onRejected(current)
        return response
    }

    // El token no debe acabar en logs ni en mensajes de error.
    override fun toString(): String = "DiscogsAuthInterceptor(apiHost=$apiHost)"

    companion object {
        const val DISCOGS_API_HOST = "api.discogs.com"
        const val AUTHORIZATION = "Authorization"
        private const val HTTP_UNAUTHORIZED = 401
    }
}
