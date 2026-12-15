package com.bibliovinilo.ui.viewer

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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

/**
 * Visor 3D del disco (RF-10, T-61): funda con la portada y el vinilo asomando, con su color.
 * [label] es la imagen de la etiqueta central (la de la etiqueta, la portada o la genérica).
 * Arrastrar gira la cámara y pellizcar hace zoom (gestos por defecto de SceneView).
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
    spin: Boolean = true,
    // Performance: la calidad por defecto se queda en ~30 fps en gama media (ADR-007).
    renderQuality: RenderQuality = RenderQuality.Performance,
    frameRatePolicy: FrameRatePolicy = FrameRatePolicy.OnDemand(),
    onFrame: ((frameTimeNanos: Long) -> Unit)? = null,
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
    val faceMaterial = remember(materialLoader) {
        materialLoader.createTextureInstance(textures.face, false, 0f, FACE_ROUGHNESS, FACE_REFLECTANCE)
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

    var disc: Node? = null
    SceneView(
        // Fondo transparente: se ve la pared de la app detrás de la escena (§5).
        modifier = modifier.background(MaterialTheme.colorScheme.background),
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
        cameraManipulator = rememberCameraManipulator(
            orbitRadius = ORBIT_RADIUS,
            targetPosition = Float3(TARGET_X, 0f, 0f),
        ),
        onFrame = onFrame,
        onAnimationFrame = if (spin) {
            { nanos -> disc?.rotation = Float3(0f, 0f, -spinAngle(nanos)) }
        } else {
            null
        },
    ) {
        // Funda: caja fina con la portada delante.
        CubeNode(size = Float3(SLEEVE, SLEEVE, SLEEVE_DEPTH), materialInstance = sleeveMaterial)
        PlaneNode(
            size = Float3(SLEEVE, SLEEVE, 0f),
            materialInstance = coverMaterial,
            position = Float3(0f, 0f, SLEEVE_DEPTH / 2 + 0.0005f),
        )
        // Vinilo: asoma por la derecha, detrás de la funda, dejando ver la etiqueta.
        Node(
            position = Float3(DISC_X, 0f, -SLEEVE_DEPTH / 2 - DISC_THICKNESS),
            apply = { disc = this },
        ) {
            CylinderNode(
                radius = DISC_RADIUS,
                height = DISC_THICKNESS,
                sideCount = DISC_SIDES,
                materialInstance = edgeMaterial,
                rotation = Float3(90f, 0f, 0f),
            )
            PlaneNode(
                size = Float3(DISC_RADIUS * 2, DISC_RADIUS * 2, 0f),
                materialInstance = faceMaterial,
                position = Float3(0f, 0f, DISC_THICKNESS / 2 + 0.0003f),
            )
            PlaneNode(
                size = Float3(DISC_RADIUS * 2, DISC_RADIUS * 2, 0f),
                materialInstance = faceMaterial,
                position = Float3(0f, 0f, -DISC_THICKNESS / 2 - 0.0003f),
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

/** Giro de 33⅓ rpm a partir del reloj de fotogramas. */
private fun spinAngle(nanos: Long): Float = (nanos / 1_000_000_000.0 * SPIN_DEGREES_PER_SECOND % 360).toFloat()

/** La portada como cuadrado de [TEXTURE_PX] (recorte centrado), el tamaño fijo de la textura. */
private fun squareTexture(cover: Bitmap): Bitmap {
    val side = minOf(cover.width, cover.height)
    val square = Bitmap.createBitmap(cover, (cover.width - side) / 2, (cover.height - side) / 2, side, side)
    return square.scale(TEXTURE_PX, TEXTURE_PX).copy(Bitmap.Config.ARGB_8888, false)
}

private fun plainTexture(color: Color): Bitmap =
    createBitmap(TEXTURE_PX, TEXTURE_PX).apply { eraseColor(color.toArgb()) }

private const val TEXTURE_PX = VINYL_TEXTURE_PX

/** Distancia de la cámara: la funda y el vinilo ocupan casi todo el ancho en vertical. */
private const val ORBIT_RADIUS = 1.35f

/** El centro del conjunto funda + vinilo, para que la cámara gire a su alrededor. */
private const val TARGET_X = 0.1f
private const val SLEEVE = 0.315f
private const val SLEEVE_DEPTH = 0.004f
private const val FACE_ROUGHNESS = 0.6f
private const val FACE_REFLECTANCE = 0.15f
private const val DISC_RADIUS = 0.15f

/** El vinilo sale lo justo para que se vea la etiqueta entera (radio 0,34 del disco). */
private const val DISC_X = 0.2f
private const val DISC_THICKNESS = 0.0015f
private const val DISC_SIDES = 96
private const val SPIN_DEGREES_PER_SECOND = 200.0 // 33⅓ rpm
