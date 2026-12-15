package com.bibliovinilo.data.catalog

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliovinilo.BuildConfig
import com.bibliovinilo.data.catalog.discogs.DiscogsCatalogProvider
import com.bibliovinilo.data.network.HttpClientFactory
import com.bibliovinilo.di.CatalogModule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T-21 · Prueba manual del token contra la API real de Discogs, con el cliente de producción
 * (token, User-Agent, limitador). No se ejecuta en la batería normal: hay que pedirla con
 *
 *   adb shell am instrument -w -e live true -e class com.bibliovinilo.data.catalog.DiscogsLiveTest \
 *     com.bibliovinilo.debug.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4::class)
class DiscogsLiveTest {

    private lateinit var provider: DiscogsCatalogProvider

    @Before
    fun setUp() {
        assumeTrue(
            "Prueba en vivo desactivada (usa -e live true)",
            InstrumentationRegistry.getArguments().getString("live") == "true",
        )
        assumeTrue("Sin token en secrets.properties", BuildConfig.DEV_DISCOGS_TOKEN.isNotBlank())
        val json = CatalogModule.provideJson()
        val client = HttpClientFactory.create(BuildConfig.USER_AGENT, BuildConfig.DEV_DISCOGS_TOKEN)
        provider = DiscogsCatalogProvider(CatalogModule.provideDiscogsApi(client, json), json)
    }

    @Test
    fun realBarcodeSearchReturnsSeveralVinylEditions() = runBlocking {
        val results = provider.searchByBarcode("5099902987613")
        assertTrue("Esperaba varias ediciones, hubo ${results.size}", results.size >= 3)
        assertTrue("Falta la edición europea de 2016", results.any { it.externalId == "9287809" })
        // Discogs busca el código en cualquier identificador (también matrices), así que puede
        // colarse otro disco: el usuario elige la suya en el selector de ediciones (RF-02).
        assertTrue(results.count { it.title.contains("Dark Side", ignoreCase = true) } >= results.size / 2)
    }

    @Test
    fun realReleaseDetailIsAuthenticatedAndComplete() = runBlocking {
        val detail = provider.getRelease("9287809")
        assertEquals("The Dark Side Of The Moon", detail.title)
        assertEquals("Pink Floyd", detail.artistDisplay)
        // Las imágenes solo se entregan a peticiones autenticadas: prueba de que el token vale.
        assertTrue("Sin imágenes: ¿token no válido?", detail.images.isNotEmpty())
    }
}
