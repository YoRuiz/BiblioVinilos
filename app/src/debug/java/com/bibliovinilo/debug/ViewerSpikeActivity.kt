package com.bibliovinilo.debug

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliovinilo.data.db.CollectionList
import com.bibliovinilo.data.repository.CollectionRepository
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.ui.collection.toItem
import kotlinx.serialization.json.Json
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.ui.theme.BiblioViniloTheme
import com.bibliovinilo.ui.viewer.VinylViewer
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.RenderQuality
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Spike T-60 (solo depuración): el visor 3D con los discos de la Biblioteca y un contador de fps.
 * Se abre con `adb shell am start -n com.bibliovinilo.debug/com.bibliovinilo.debug.ViewerSpikeActivity`.
 * Cada segundo deja en el log (etiqueta T60) los fotogramas presentados.
 */
@AndroidEntryPoint
class ViewerSpikeActivity : ComponentActivity() {

    @Inject lateinit var repository: CollectionRepository

    @Inject lateinit var json: Json

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Variantes para medir: --es quality Performance|Default|Cinematic --ez continuous true
        val quality = RenderQuality.valueOf(intent.getStringExtra("quality") ?: "Performance")
        val policy = if (intent.getBooleanExtra("continuous", false)) FrameRatePolicy.Continuous() else FrameRatePolicy.OnDemand()
        Log.i("T60", "quality=$quality policy=$policy")
        // Con la Biblioteca vacía (p. ej. en un móvil recién instalado) se usan discos de demostración.
        val items = repository.observeList(CollectionList.LIBRARY).map { list ->
            list.map { it.toItem(json) }.map { SpikeDisc(it.title, it.coverPath, null, it.vinyl, it.releaseId.hashCode()) }.ifEmpty { DEMO }
        }
        setContent {
            BiblioViniloTheme {
                val library by items.collectAsStateWithLifecycle(emptyList())
                var selected by remember { mutableIntStateOf(0) }
                var fps by remember { mutableIntStateOf(0) }
                val counter = remember { FpsCounter { fps = it; Log.i("T60", "fps=$it") } }
                val item = library.getOrNull(selected)
                val cover by produceState<Bitmap?>(null, item) {
                    value = item?.coverPath?.let { path -> withContext(Dispatchers.IO) { decodeScaled(path) } }
                        ?: item?.demoCover?.let(::demoCover)
                }
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        library.forEachIndexed { index, it ->
                            FilterChip(selected = index == selected, onClick = { selected = index }, label = { Text(it.title) })
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (item != null) {
                            VinylViewer(
                                cover = cover,
                                vinyl = item.vinyl,
                                seed = item.seed,
                                modifier = Modifier.fillMaxSize(),
                                renderQuality = quality,
                                frameRatePolicy = policy,
                                onFrame = counter::onFrame,
                            )
                        }
                        Text("$fps fps", Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

/** Un disco para el visor de prueba: de la Biblioteca o de demostración. */
private data class SpikeDisc(
    val title: String,
    val coverPath: String?,
    val demoCover: Long?,
    val vinyl: VinylColor,
    val seed: Int,
)

private val DEMO = listOf(
    SpikeDisc("Negro", null, 0xFF2F6F8F, VinylColor.BLACK, 1),
    SpikeDisc("Jaspeado", null, 0xFFEF5A3C, VinylColor("marbled", "#8E2B1F", VinylFinish.MARBLED), 2),
    SpikeDisc("Salpicado", null, 0xFF5F7F50, VinylColor("splatter", "#F2C94C", VinylFinish.SPLATTER), 3),
    SpikeDisc("Transparente", null, 0xFF6FA8DC, VinylColor("clear", "#D96C9A", VinylFinish.TRANSLUCENT), 4),
)

/** Portada de demostración: degradado con círculos, 1024 px. */
private fun demoCover(argb: Long): Bitmap {
    val size = 1024
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val base = argb.toInt()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.shader = android.graphics.LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), base, 0xFF1F1C19.toInt(), android.graphics.Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
    paint.shader = null
    paint.color = 0xFFF4EEE6.toInt()
    canvas.drawCircle(size * 0.62f, size * 0.38f, size * 0.22f, paint)
    paint.color = 0xFFF2C94C.toInt()
    canvas.drawCircle(size * 0.32f, size * 0.70f, size * 0.12f, paint)
    return bitmap
}

/** Cuenta los fotogramas presentados en cada segundo. */
private class FpsCounter(private val report: (Int) -> Unit) {
    private var windowStart = 0L
    private var frames = 0

    fun onFrame(nanos: Long) {
        if (windowStart == 0L) windowStart = nanos
        frames++
        if (nanos - windowStart >= 1_000_000_000L) {
            report(frames)
            frames = 0
            windowStart = nanos
        }
    }
}

/** Portada reducida a como mucho 1024 px (plan técnico §5). */
private fun decodeScaled(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}
