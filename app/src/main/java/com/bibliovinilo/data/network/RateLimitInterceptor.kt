package com.bibliovinilo.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Aplica un [RateLimiter] por host. Los hosts sin límite configurado pasan sin esperar.
 * Debe ir después de [RetryOnThrottlingInterceptor] para que cada reintento también cuente.
 */
class RateLimitInterceptor(private val limitsByHost: Map<String, RateLimiter>) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        limitsByHost[chain.request().url.host.lowercase()]?.acquire()
        return chain.proceed(chain.request())
    }
}
