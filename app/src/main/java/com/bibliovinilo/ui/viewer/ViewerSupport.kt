package com.bibliovinilo.ui.viewer

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import com.google.android.filament.Filament
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Si el móvil puede mostrar la escena 3D; si no, el visor enseña el disco en 2D (RF-10, RNF-04). */
fun interface ViewerSupport {
    fun canRender3d(): Boolean
}

/** Filament necesita OpenGL ES 3.0 y sus bibliotecas nativas para la arquitectura del móvil. */
class DeviceViewerSupport @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ViewerSupport {

    override fun canRender3d(): Boolean = hasGles3() && filamentLoads()

    private fun hasGles3(): Boolean {
        val activities = context.getSystemService(ActivityManager::class.java) ?: return false
        return activities.deviceConfigurationInfo.reqGlEsVersion >= GLES_3_0
    }

    private fun filamentLoads(): Boolean = try {
        Filament.init()
        true
    } catch (e: UnsatisfiedLinkError) {
        // Sin las bibliotecas de Filament para este móvil: se queda en 2D en lugar de cerrarse.
        Log.w(TAG, "Visor 3D no disponible", e)
        false
    }

    private companion object {
        const val GLES_3_0 = 0x30000
        const val TAG = "VinylViewer"
    }
}
