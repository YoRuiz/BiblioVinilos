package com.bibliovinilo.ui.viewer

import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import dev.romainguy.kotlin.math.Float2
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.bibliovinilo.domain.catalog.VinylColor
import com.bibliovinilo.domain.catalog.VinylFinish
import com.bibliovinilo.ui.components.VINYL_TEXTURE_PX
import com.bibliovinilo.ui.components.baseColor
import com.bibliovinilo.ui.components.renderVinylFace
import com.bibliovinilo.ui.theme.BiblioPalette
import com.google.android.filament.Engine
import com.google.android.filament.Texture
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.RenderQuality
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.node.Node
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.texture.ImageTexture
import io.github.sceneview.texture.setBitmap
import kotlinx.coroutines.delay

/**
 * Visor 3D del disco (RF-10, T-61, T-62): funda con la portada y el vinilo, con su color o, en un
 * picture disc, con la portada como imagen del disco. Al abrirse, el vinilo sale de la funda y gira.
 * [label] es la imagen de la etiqueta central (la de la etiqueta, la portada o la genérica).
 * Arrastrar gira la cámara y pellizcar hace zoom (gestos por defecto de SceneView).
 * Con [discs] > 1 (un doble LP, una caja) salen todos, escalonados (T-64).
 *
 * Medidas en metros, como un LP: funda de 31,5 cm y vinilo de 30 cm.
 */
@Composable
fun VinylViewer(
    cover: Bitmap?,
    label: Bitmap?,
    vinyl: VinylColor,
    seed: Int,
    modifier: Modifier = Modifier,
    discs: Int = 1,
    spin: Boolean = true,
    // Performance: la calidad por defecto se queda en ~30 fps en gama media (ADR-007).
    renderQuality: RenderQuality = RenderQuality.Performance,
    frameRatePolicy: FrameRatePolicy = FrameRatePolicy.OnDemand(),
    onFrame: ((frameTimeNanos: Long) -> Unit)? = null,
    /** Cuando la escena ya se ve; el vinilo empieza a salir entonces, no antes. */
    onReady: () -> Unit = {},
) {
    val engine = rememberEngine()
    // Filament aborta si se destruye una textura que un material aún usa. Por eso las texturas
    // viven lo que el visor y solo se reescribe su contenido. Se destruyen al final, después de
    // los materiales: Compose olvida en orden inverso y este efecto va antes del MaterialLoader.
    val textures = remember(engine) { ViewerTextures(engine) }
    DisposableEffect(textures) { onDispose { textures.destroy() } }
    val materialLoader = rememberMaterialLoader(engine)

    val face = remember(cover, label, vinyl, seed) {
        renderVinylFace(
            vinyl,
            seed,
            picture = cover?.asImageBitmap()?.takeIf { vinyl.finish == VinylFinish.PICTURE },
            label = label?.asImageBitmap(),
            sizePx = TEXTURE_PX,
        ).asAndroidBitmap()
    }
    val sleeveFront = remember(cover) { cover?.let(::squareTexture) ?: plainTexture(BiblioPalette.Oak) }
    SideEffect { textures.update(face = face, cover = sleeveFront) }

    // createTextureInstance(textura, opaco, metálico, rugosidad, reflectancia).
    // Sin destrucción explícita: el MaterialLoader libera las suyas al salir del visor.
    // Poco brillo: con más reflectancia el negro salía gris claro y la etiqueta lavada (sobre todo en tema oscuro).
    // Opaca salvo en los traslúcidos: así cada disco tapa de verdad al de detrás (prueba de
    // profundidad) sea cual sea el orden de dibujo. El agujero central sale oscuro, como uno real.
    val opaqueFace = vinyl.finish != VinylFinish.TRANSLUCENT
    val faceMaterial = remember(materialLoader, opaqueFace) {
        materialLoader.createTextureInstance(textures.face, opaqueFace, 0f, FACE_ROUGHNESS, FACE_REFLECTANCE)
    }
    // La portada sin iluminación: sale con sus colores reales también con RenderQuality.Performance,
    // que apaga el posprocesado y oscurecía la imagen (ADR-007).
    val coverMaterial = remember(materialLoader) { materialLoader.createImageInstance(textures.cover) }
    val sleeveMaterial = remember(materialLoader) {
        materialLoader.createColorInstance(BiblioPalette.Oak, 0f, 0.9f, 0.2f)
    }
    // El canto solo lleva color, sin textura: se puede sustituir sin riesgo.
    val edgeMaterial = remember(materialLoader, vinyl) {
        materialLoader.createColorInstance(vinyl.baseColor(), 0f, 0.4f, 0.5f)
    }
    DisposableEffect(edgeMaterial) { onDispose { materialLoader.destroyMaterialInstance(edgeMaterial) } }

    // Los primeros fotogramas del motor aún no llegan a la pantalla: se espera a unos cuantos.
    var ready by remember { mutableStateOf(false) }
    val pullOut = rememberPullOut(key = vinyl to seed, start = ready)
    // Recordado: el visor se recompone al empezar y acabar la salida, y el nodo solo se entrega al crearse.
    val shown = discs.coerceIn(1, MAX_DISCS_SHOWN)
    val motion = remember(shown) { DiscMotion(shown) }
    val sleeveDepth = sleeveDepth(shown)
    SceneView(
        // Fondo transparente: se ve lo que haya detrás (la pared de la app y, mientras arranca, el disco en 2D).
        modifier = modifier,
        surfaceType = SurfaceType.TextureSurface,
        isOpaque = false,
        renderQuality = renderQuality,
        frameRatePolicy = frameRatePolicy,
        engine = engine,
        materialLoader = materialLoader,
        // Luz ambiental (IBL) neutra de SceneView, sin cielo: detrás se ve la pared.
        environment = rememberEnvironment(rememberEnvironmentLoader(engine), isOpaque = false),
        // El encuadre lo fija la cámara: el disco girando no debe reencuadrar la escena.
        autoCenterContent = false,
        autoFitContent = false,
        // Con más discos el conjunto es más ancho: la cámara se aleja y se centra en él.
        cameraManipulator = rememberCameraManipulator(
            orbitRadius = ORBIT_RADIUS * groupWidth(shown) / groupWidth(1),
            targetPosition = Float3(groupCenterX(shown), 0f, 0f),
        ),
        onFrame = { nanos ->
            onFrame?.invoke(nanos)
            if (!ready && ++motion.frames >= FRAMES_BEFORE_READY) {
                ready = true
                onReady()
            }
        },
        // Sin callback cuando no hay nada que mover: la escena deja de pedir fotogramas.
        onAnimationFrame = if (ready && !spin && !pullOut.isRunning) null else { nanos ->
            motion.onFrame(nanos, pullOut.value, spin)
        },
    ) {
        // Funda: caja fina con la portada delante.
        CubeNode(size = Float3(SLEEVE, SLEEVE, sleeveDepth), materialInstance = sleeveMaterial)
        PlaneNode(
            size = Float3(SLEEVE, SLEEVE, 0f),
            materialInstance = coverMaterial,
            position = Float3(0f, 0f, sleeveDepth / 2 + 0.0005f),
        )
        // Vinilos: empiezan dentro de la funda (entre sus dos caras) y salen por la derecha.
        // El 0 es el de delante; los de detrás salen más, y se ve su borde a la derecha.
        for (index in 0 until shown) Node(
            position = Float3(0f, 0f, discZ(index, shown)),
            apply = { motion.nodes[index] = this },
        ) {
            CylinderNode(
                radius = DISC_RADIUS,
                height = DISC_THICKNESS,
                sideCount = DISC_SIDES,
                materialInstance = edgeMaterial,
                rotation = Float3(90f, 0f, 0f),
            )
            // Caras redondas, no cuadradas: con varios discos, las esquinas transparentes de un
            // cuadrado tapaban al disco de detrás y se veían como cuñas grises (T-64).
            // La forma está en el cuadrado [0, 2R] para que su UV (posición × escala) vaya de 0 a 1
            // como la del plano; la posición la devuelve al centro del disco.
            ShapeNode(
                polygonPath = DISC_OUTLINE,
                uvScale = Float2(1f / (DISC_RADIUS * 2)),
                materialInstance = faceMaterial,
                position = Float3(-DISC_RADIUS, -DISC_RADIUS, DISC_THICKNESS / 2 + 0.0003f),
            )
            ShapeNode(
                polygonPath = DISC_OUTLINE,
                uvScale = Float2(1f / (DISC_RADIUS * 2)),
                materialInstance = faceMaterial,
                // Girada media vuelta para mirar hacia atrás: x pasa a ser -x, de ahí el +R.
                position = Float3(DISC_RADIUS, -DISC_RADIUS, -DISC_THICKNESS / 2 - 0.0003f),
                rotation = Float3(0f, 180f, 0f),
            )
        }
    }
}

/** Las dos texturas del visor, de tamaño fijo para poder reescribirlas. */
private class ViewerTextures(private val engine: Engine) {
    val face: Texture = blank()
    val cover: Texture = blank()
    private var shownFace: Bitmap? = null
    private var shownCover: Bitmap? = null

    fun update(face: Bitmap, cover: Bitmap) {
        if (face !== shownFace) {
            this.face.replace(face)
            shownFace = face
        }
        if (cover !== shownCover) {
            this.cover.replace(cover)
            shownCover = cover
        }
    }

    /**
     * `setBitmap` solo cambia el nivel 0; los mipmaps (los que se usan al verla más pequeña)
     * se rehacen aparte, o se quedan con la imagen anterior y la escena sale velada.
     */
    private fun Texture.replace(bitmap: Bitmap) {
        setBitmap(engine, bitmap)
        generateMipmaps(engine)
    }

    fun destroy() {
        engine.destroyTexture(face)
        engine.destroyTexture(cover)
    }

    private fun blank(): Texture = ImageTexture.Builder().bitmap(plainTexture(Color.Transparent)).build(engine)
}

/** Posición y giro de los vinilos, fotograma a fotograma. */
private class DiscMotion(private val discs: Int) {
    val nodes = arrayOfNulls<Node>(discs)
    var frames = 0
    private var degrees = 0f
    private var lastFrame = 0L

    fun onFrame(nanos: Long, progress: Float, spin: Boolean) {
        // Gira solo cuando ya está fuera, como en un tocadiscos (33⅓ rpm).
        val turning = spin && progress >= SPIN_FROM && lastFrame != 0L
        if (turning) degrees = (degrees + (nanos - lastFrame) / NANOS_PER_SECOND * SPIN_DEGREES_PER_SECOND) % 360f
        nodes.forEachIndexed { index, disc ->
            disc ?: return@forEachIndexed
            disc.position = Float3(discX(index) * progress, 0f, discZ(index, discs))
            if (turning) disc.rotation = Float3(0f, 0f, -degrees)
        }
        lastFrame = nanos
    }
}

/**
 * Cuánto ha salido el vinilo de la funda: de 0 (dentro) a 1 (fuera), con un rebote ligero (§5).
 * Vuelve a empezar al cambiar [key]. Si el sistema tiene las animaciones quitadas, Compose
 * termina la animación al instante y el disco aparece ya fuera.
 */
@Composable
internal fun rememberPullOut(key: Any?, start: Boolean = true): Animatable<Float, AnimationVector1D> {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(progress, start) {
        if (!start) return@LaunchedEffect
        delay(PULL_OUT_DELAY_MS)
        progress.animateTo(1f, spring(dampingRatio = PULL_OUT_DAMPING, stiffness = Spring.StiffnessVeryLow))
    }
    return progress
}

private const val PULL_OUT_DELAY_MS = 250L
private const val FRAMES_BEFORE_READY = 30
private const val PULL_OUT_DAMPING = 0.6f

/** El disco empieza a girar cuando ya casi ha salido. */
private const val SPIN_FROM = 0.95f
private const val NANOS_PER_SECOND = 1_000_000_000f

/** La portada como cuadrado de [TEXTURE_PX] (recorte centrado), el tamaño fijo de la textura. */
private fun squareTexture(cover: Bitmap): Bitmap {
    val side = minOf(cover.width, cover.height)
    val square = Bitmap.createBitmap(cover, (cover.width - side) / 2, (cover.height - side) / 2, side, side)
    return square.scale(TEXTURE_PX, TEXTURE_PX).copy(Bitmap.Config.ARGB_8888, false)
}

private fun plainTexture(color: Color): Bitmap =
    createBitmap(TEXTURE_PX, TEXTURE_PX).apply { eraseColor(color.toArgb()) }

private const val TEXTURE_PX = VINYL_TEXTURE_PX

/** Distancia de la cámara con un disco: la funda y el vinilo ocupan casi todo el ancho en vertical. */
private const val ORBIT_RADIUS = 1.5f
internal const val SLEEVE = 0.315f
private const val SLEEVE_DEPTH = 0.004f

/** Discos que se dibujan como máximo; una caja con más muestra estos (RF-10). */
internal const val MAX_DISCS_SHOWN = 4

/** Separación entre discos dentro de la funda y cuánto más sale cada uno de los de detrás. */
private const val DISC_GAP = 0.004f
internal const val FAN_STEP = 0.05f

/** Hasta dónde sale el disco [index] (0, el de delante). */
internal fun discX(index: Int): Float = DISC_X + index * FAN_STEP

/** Profundidad del disco [index] de [discs]: el 0, delante; todos dentro de la funda. */
private fun discZ(index: Int, discs: Int): Float = ((discs - 1) / 2f - index) * DISC_GAP

/** La funda es más gruesa cuantos más discos lleva. */
private fun sleeveDepth(discs: Int): Float = maxOf(SLEEVE_DEPTH, discs * DISC_GAP)

/** Ancho del conjunto: de la izquierda de la funda al borde del último disco. */
internal fun groupWidth(discs: Int): Float = SLEEVE / 2 + discX(discs - 1) + DISC_RADIUS

/** El centro del conjunto, para que la cámara gire a su alrededor. */
private fun groupCenterX(discs: Int): Float = (discX(discs - 1) + DISC_RADIUS - SLEEVE / 2) / 2
private const val FACE_ROUGHNESS = 0.6f
private const val FACE_REFLECTANCE = 0.15f
internal const val DISC_RADIUS = 0.15f

/** Hasta dónde sale el vinilo: lo justo para que se vea la etiqueta entera (radio 0,34 del disco). */
internal const val DISC_X = 0.24f
private const val DISC_THICKNESS = 0.0015f
private const val DISC_SIDES = 96

/** Contorno de la cara del disco: círculo de [DISC_RADIUS] centrado en (R, R), en sentido antihorario. */
private val DISC_OUTLINE: List<Float2> = List(DISC_SIDES) { side ->
    val angle = 2 * PI * side / DISC_SIDES
    Float2(DISC_RADIUS * (1 + cos(angle).toFloat()), DISC_RADIUS * (1 + sin(angle).toFloat()))
}
private const val SPIN_DEGREES_PER_SECOND = 200f // 33⅓ rpm
