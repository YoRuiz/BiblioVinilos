package com.bibliovinilo.data.network

import okhttp3.Interceptor
import okhttp3.Response

/** User-Agent identificativo en todas las peticiones (P-07: términos de Discogs y MusicBrainz). */
class UserAgentInterceptor(private val userAgent: String) : Interceptor {
    init {
        require(userAgent.isNotBlank()) { "El User-Agent no puede estar vacío" }
    }

    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build())
}
