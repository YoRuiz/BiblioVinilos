package com.bibliovinilo.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Autentica las peticiones a la API de Discogs con el token personal (plan técnico §3.1).
 *
 * - El token va en la cabecera `Authorization`, nunca en la URL (CLAUDE.md, P-08).
 * - Solo se envía al host de la API: MusicBrainz, Cover Art Archive o los servidores
 *   de imágenes nunca lo reciben.
 * - Sin token (build sin `secrets.properties`) la petición sale sin autenticar.
 */
class DiscogsAuthInterceptor(
    private val token: String,
    private val apiHost: String = DISCOGS_API_HOST,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (token.isBlank() || !request.url.host.equals(apiHost, ignoreCase = true)) {
            return chain.proceed(request)
        }
        return chain.proceed(
            request.newBuilder().header("Authorization", "Discogs token=$token").build(),
        )
    }

    // El token no debe acabar en logs ni en mensajes de error.
    override fun toString(): String = "DiscogsAuthInterceptor(apiHost=$apiHost)"

    companion object {
        const val DISCOGS_API_HOST = "api.discogs.com"
    }
}
