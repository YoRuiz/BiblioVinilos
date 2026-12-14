package com.bibliovinilo

import android.app.Application
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.bibliovinilo.data.repository.CollectionService
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class BiblioViniloApp : Application(), SingletonImageLoader.Factory {

    /** El mismo cliente de la app: las portadas salen con el User-Agent identificativo (P-07). */
    @Inject
    lateinit var okHttpClient: OkHttpClient

    @Inject
    lateinit var collectionService: CollectionService

    override fun onCreate() {
        super.onCreate()
        // Si la app se cerró con un «Deshacer» pendiente (RF-08), lo borrado se limpia ahora,
        // con su portada (ADR-005). Un fallo aquí no debe impedir abrir la app.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { collectionService.purgeOrphans() }
                .onFailure { Log.w(TAG, "No se ha podido limpiar la colección", it) }
        }
    }

    private companion object {
        const val TAG = "BiblioViniloApp"
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient })) }
        .build()
}
