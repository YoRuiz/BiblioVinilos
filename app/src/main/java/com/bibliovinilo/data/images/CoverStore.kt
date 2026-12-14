package com.bibliovinilo.data.images

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/**
 * Portadas guardadas en el almacenamiento privado de la app (RNF-10, ADR-005): una por
 * edición, `<dir>/<releaseId>.img`. Se descargan con el cliente común (User-Agent, P-07)
 * y se borran cuando la edición deja de estar en las listas.
 */
class CoverStore(
    private val dir: File,
    private val client: OkHttpClient,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {

    /**
     * Descarga la imagen y devuelve la ruta local, o `null` si no se pudo (sin conexión,
     * error del servidor o respuesta vacía): la edición se guarda igual sin portada local (P-03).
     */
    suspend fun download(releaseId: String, url: String): String? = withContext(io) {
        val target = fileFor(releaseId)
        val partial = File(dir, "$releaseId.part")
        try {
            dir.mkdirs()
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body.byteStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
            }
            if (partial.length() == 0L || !partial.renameTo(target)) {
                partial.delete()
                return@withContext null
            }
            target.absolutePath
        } catch (_: IOException) {
            partial.delete()
            null
        } catch (_: IllegalArgumentException) {
            null // URL mal formada
        }
    }

    /** Borra la portada guardada de una edición, si la hay. */
    suspend fun delete(releaseId: String) = withContext(io) {
        fileFor(releaseId).delete()
        Unit
    }

    fun fileFor(releaseId: String): File = File(dir, "$releaseId.img")

    companion object {
        const val DIR_NAME = "covers"
    }
}
