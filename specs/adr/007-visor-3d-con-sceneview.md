# ADR-007 · Visor 3D con SceneView (resultado del spike T-60)

- **Estado:** aceptado
- **Fecha:** 2026-12-15
- **Requisitos:** RF-10, RNF-04, T-60 (prepara T-61…T-63)
- **Afecta a:** plan técnico §1 (tabla de stack) y §5

## Contexto
RF-10 pide una escena 3D con la funda y el vinilo, que se pueda girar y ampliar. RNF-04 pide al menos 30 fps en un móvil de gama media sin bloquear la ficha. El plan proponía SceneView (motor Filament), pendiente de validar con un spike.

El propietario descartó una alternativa en 2,5D hecha con Compose y eligió 3D real con SceneView (2026-12-15).

## Decisión
Se usa **SceneView 4.79.0** (`io.github.sceneview:sceneview`, que incluye Filament 1.77.3), con el composable `SceneView { }` de la API 4.x.

- **Geometría procedural, sin modelos glTF:**
  - Funda: `CubeNode` fino, con un `PlaneNode` delante que lleva la portada.
  - Vinilo: `CylinderNode` de 96 lados para el canto y dos `PlaneNode` con la textura de la cara.
- **Textura del vinilo:** se dibuja con `drawVinylFace`, la misma función que la estantería (color, acabado, surcos, etiqueta con la portada). Es transparente fuera del disco y en el agujero.
- **Fondo:** superficie transparente (`SurfaceType.TextureSurface`, `isOpaque = false`) con la luz ambiental neutra de SceneView y sin cielo, para que detrás se vea la pared de la app (§5).
- **Gestos:** cámara orbital con `rememberCameraManipulator`; encuadre fijo (`autoFitContent = false`), para que el disco girando no reencuadre la escena.
- **`RenderQuality.Performance`** por defecto: la calidad por defecto de SceneView no alcanza los fps en el móvil de gama media (ver mediciones).
- **Ciclo de vida de las texturas:** Filament aborta el proceso si se destruye una textura que un material todavía usa.
  - Las texturas tienen tamaño fijo (1024 px) y viven lo que el visor.
  - Al cambiar la portada o el disco solo se reescribe su contenido (`Texture.setBitmap`).
  - Se destruyen al final, después de los materiales.

## Mediciones
El visor muestra el disco girando a 33⅓ rpm. Se cuentan los fotogramas presentados por segundo (`onFrame`).

| Dispositivo | Configuración | fps |
|---|---|---|
| Emulador (API 37, pantalla a 60 Hz) | Default | 58–61 |
| Redmi Note 14 Pro (Helio G100-Ultra MT6789, Mali-G57 MC2, Android 16, pantalla a 120 Hz) | Default, a demanda | 27–36 |
| Ídem | Default, continuo | 28–36 |
| Ídem | Performance, a demanda | 96–104 |
| Ídem | Performance, continuo | 92–102 |
| Ídem | Performance, más de 60 s girando la cámara sin parar | 118–120 |

Con Performance, RNF-04 (≥ 30 fps) se cumple con mucho margen. No hubo ningún cierre de la app.

## Consecuencias
- **Tamaño del APK:**
  - Unos 7,4 MB de librerías nativas por arquitectura.
  - Unos 4 MB de *assets*: el entorno de luz `.ktx` y los materiales `.filamat`.
  - Con minSdk 31 todos los móviles compatibles son de 64 bits, así que en T-80 la versión *release* se limita a `arm64-v8a`.
- **Aspecto:** en el spike la portada salía oscura y velada y el jaspeado apenas se veía. En T-61 se vio que no era cosa de Performance (con la calidad por defecto pasaba igual): al cambiar la imagen de una textura con `setBitmap` solo cambia el nivel 0 y los mipmaps conservaban la imagen transparente inicial. Ahora se rehacen con `generateMipmaps` cada vez que cambia la imagen. La portada, además, va sin iluminación (`createImageInstance`) para que salga con sus colores reales.
- **Toolchain:** SceneView 4.79 se compila con Kotlin 2.4.21 y pide AGP 9.4 o superior, que es lo que usamos. Actualizar SceneView puede obligar a actualizar el toolchain.
- **Documentación:** la de SceneView mezcla las API 2.x (`Scene`, `rememberNodes`) y 4.x. La API se ha comprobado sobre el propio AAR (firmas y nombres de parámetros).
- **Herramienta de medición:** la pantalla de prueba `ViewerSpikeActivity` (solo en depuración, se abría con `adb`) sirvió para medir en T-61…T-63 y se retiró al cerrar la Fase 6 (T-63).

## Alternativas descartadas
- **2,5D con Compose:** sin dependencias nuevas, pero sin giro libre. Descartada por el propietario.
- **Filament directo:** mismo motor, pero mucho más código propio (cámara, gestos, ciclo de vida).
- **OpenGL ES a mano:** demasiado trabajo para el alcance de la app.
