# 03 · Tareas — BiblioVinilo v1

> Orden de implementación. Cada tarea indica los requisitos que cubre.
> Estado: `[ ]` pendiente · `[~]` en curso · `[x]` hecha · ⛔ bloqueada por una pregunta abierta · ⏸️ aplazada.
> Revisión 4 (2026-12-14): todas las preguntas resueltas; ninguna tarea bloqueada. Copia de seguridad aplazada.

## Fase 0 · Cimientos
- [x] **T-00** Crear el proyecto Android (Kotlin, Compose, Hilt, Room, version catalog), `minSdk` 31 y `targetSdk` al último estable. *Hecho:* compila y arranca en el móvil con navegación vacía entre Biblioteca, Wishlist y Buscar. — _Hecho 2026-12-14. Verificado en emulador API 37 (no había móvil conectado; pendiente probar en el móvil real). Desviación: `compileSdk` 37.2 (lo exige Compose 1.13); `targetSdk` 37._
- [x] **T-01** Configurar el Secrets Gradle Plugin: `secrets.properties` (ignorado) y `secrets.defaults.properties` (versionado) → `BuildConfig.DISCOGS_TOKEN` y `BuildConfig.USER_AGENT`. [P-08] — _Hecho 2026-12-14 con Secrets Gradle Plugin 2.0.1 (compatible con AGP 9.5)._
- [x] **T-02** Tema propio escandinavo pop (paleta fija claro/oscuro, DM Sans, formas), strings en español, componentes base. [Espec. §5, RNF-06, RNF-07, RNF-08] — _Hecho 2026-12-14. DM Sans variable (OFL, licencia en `res/raw`), formas, `PillButton`, `EmptyState` ilustrado, `SectionHeader`, `BiblioMotion`. Contraste AA verificado por test: los acentos van como relleno con texto en Tinta (blanco sobre coral solo da 3,4:1) y los neutros secundarios son mezclas de Tinta/Crema con el fondo, sin tonos nuevos. Tests de UI ejecutados con `adb am instrument` (el emulador falla al desinstalar vía Gradle)._
- [x] **T-05** Logo placeholder + icono adaptativo + splash. [Espec. §5] — _Hecho 2026-12-14. Vinilo negro con etiqueta coral sobre amarillo sol (`ic_launcher_foreground`, vectorial); composable `BiblioLogo` con el nombre para usarlo en Acerca de (T-71). Splash con la API nativa de Android 12 (sin librería `core-splashscreen`, innecesaria con minSdk 31). Desviación: sin capa monocroma en el icono, porque el icono temático usa colores del sistema (RNF-07)._
- [ ] **T-03** Generar el *keystore* de release (fuera del repo), configurar la firma y documentar dónde se guarda. [RNF-11]
- [x] **T-04** Registrar ADR-001 (stack nativo), ADR-002 (local-first sin backend), ADR-003 (Spotify aplazado). — _Hecho 2026-12-14 (`specs/adr/`)._

## Fase 1 · Datos locales
- [x] **T-10** Entidades, DAOs y base de datos Room con esquema exportado; `UNIQUE(release_id)` en `collection_item`. [Plan §4, R-01…R-04] — _Hecho 2026-12-14. Esquema v1 exportado en `app/schemas`; DAOs con observación por Flow, conteo, paso Wishlist → Biblioteca (RF-09) y búsqueda de huérfanas. Tests de DAO y de esquema en emulador (11). Desviaciones: el `CHECK (list IN …)` lo garantiza el tipo `CollectionList` (Room no admite CHECK en entidades); la clave foránea no borra en cascada, para que la instantánea sobreviva al "Deshacer" (RF-08) y la limpie el repositorio (T-11). Sin `fallbackToDestructiveMigration` (P-02)._
- [x] **T-11** `ReleaseRepository` y `CollectionRepository` con tests, incluidas las reglas R-01…R-04. — _Hecho 2026-12-14. `CollectionRepository` aplica RF-05 (añadir / mover desde Wishlist / ya está), RF-06 ("Ya lo tienes"), RF-08 (quitar y deshacer) y RF-09 dentro de transacciones; `ReleaseRepository` guarda instantáneas reutilizando la copia existente (P-04) y limpia huérfanas. Reloj inyectable (`java.time.Clock`). 12 tests en emulador con los escenarios Gherkin. Pendiente para T-21/T-41: los repositorios aún reciben `ReleaseEntity`; el mapeo desde los modelos de catálogo y el borrado de imágenes de huérfanas llegan con esas tareas._
- [x] **T-12** Reglas de dominio: `artistSortKey`, `titleSortKey`, comparadores y agrupaciones por artista/año/título. Tests unitarios. [RF-07] — _Hecho 2026-12-14 (`domain/sort`). Artículos: the, a, an, el, la, los, las, lo, les, le, l', die, der, das, il, gli. "Varios artistas" → clave "varios" (sección V). Títulos o artistas que empiezan por número o símbolo van a una sección "#" al principio. Al ordenar por año se puede agrupar por año o por década; el valor por defecto queda pendiente de P-13 (no bloquea: lo usa T-50). 16 tests unitarios._

## Fase 2 · Catálogo
- [x] **T-20** OkHttp con interceptores: autenticación, User-Agent, limitador de 60 peticiones/minuto y reintento ante 429. [RNF-05] — _Hecho 2026-12-14 con OkHttp 5.5.1 (`data/network`). El token solo se envía a `api.discogs.com` y nunca va en la URL ni en logs (sin interceptor de logging). Limitador por host con ventana deslizante; reintento ante 429 con `Retry-After` (tope 60 s) o espera exponencial 1-2-4 s, y cada reintento pasa por el limitador. 15 tests con MockWebServer y reloj simulado. Pendiente: el límite de MusicBrainz (1 petición/s) se configura en T-22._
- [x] **T-21** Adaptador Discogs (búsqueda por código de barras/texto, detalle). Tests con fixtures + **prueba manual** del token con una búsqueda real. — _Hecho 2026-12-14 con Retrofit 3.0.0 + kotlinx.serialization. Puerto `CatalogProvider` y modelos en `domain/catalog`; adaptador en `data/catalog/discogs`. Fixtures reales grabados (EAN 5099902987613 → 13 ediciones; edición 9287809; búsqueda vacía; 404). 18 tests unitarios. **Prueba manual con el token real superada** (`DiscogsLiveTest`, solo con `-e live true`): búsqueda y ficha autenticadas; el token no aparece en logcat. Hallazgos: (1) Discogs ignora el filtro con códigos absurdos ("0000000000000" → 2,3 millones de resultados), por eso se valida el código antes (solo EAN-8/UPC-A/EAN-13); (2) Discogs busca el código en cualquier identificador, incluidas matrices, así que pueden aparecer otros discos (2 de *Wish You Were Here* entre los 13); no se filtra porque un filtro exacto perdería 6 ediciones válidas: lo resuelve el selector de RF-02. La navegación obra → ediciones (`/masters/{id}/versions`) queda para T-32._
- [x] **T-22** Adaptador MusicBrainz + Cover Art Archive como respaldo. [RF-02] — _Hecho 2026-12-14 (`data/catalog/musicbrainz`). `FallbackCatalogProvider` es ahora el `CatalogProvider` de la app: Discogs primero; si no encuentra nada o falla, MusicBrainz; si fallan los dos, se informa del error de Discogs; si Discogs responde vacío y MusicBrainz falla, resultado vacío (búsqueda manual). La ficha se pide a la fuente según el formato del id (UUID → MusicBrainz). Límite de 1 petición/s para `musicbrainz.org` en el cliente HTTP. Fixtures reales grabados (EAN 5099902987613 → 3 ediciones exactas; búsqueda de texto; ficha; portadas; 404; 503). 22 tests unitarios nuevos y **prueba en vivo superada** (`MusicBrainzLiveTest`, con `-e live true`). Desviaciones y hallazgos: (1) MusicBrainz responde **503** cuando está saturado o se supera su límite (no 429): el reintento de T-20 pasa a cubrir 429 y 503 y se renombra `RetryOnThrottlingInterceptor`; (2) `format:vinyl` solo coincide con "Vinyl" a secas (3 resultados frente a 37), así que se enumeran los formatos de vinilo; (3) la búsqueda por código también es difusa (un EAN inexistente devolvió otro disco con score 100), por eso se descartan los resultados cuyo código no coincide, admitiendo UPC-A ↔ EAN-13; (4) Cover Art Archive redirige a archive.org y da URL `http://`, que se pasan a `https://`; sin portadas la ficha sale igualmente (P-03); (5) MusicBrainz no ofrece matrices, estilos ni créditos en esta consulta: esos campos quedan vacíos._
- [x] **T-23** `extractParticularities` y `parseVinylColor` con tests sobre ediciones reales (color, 180 g, gatefold, limitada, picture disc). [RF-04, RF-10] — _Hecho 2026-12-14 en `domain/catalog` (Kotlin puro). Vocabulario estudiado sobre 992 formatos reales de Discogs (286 textos libres distintos); fixture con 22 ediciones reales (`particularities/discogs_editions.json`) y 28 tests. Color: liso, transparente, marmoleado, salpicado y picture disc, con hex para el visor y etiqueta en español ("Vinilo azul transparente", "Vinilo salpicado (negro y blanco)"); negro si no se indica nada. Se ignoran los textos que hablan de la etiqueta, la funda o la planta ("Red Label", "Orange Labels"). Particularidades en orden fijo: color, gramaje, limitada (con n.º de copias si las notas lo dicen: "Edición limitada (25.000 copias)"), numerada, tipo de edición, reedición/remaster, carpeta y funda, contenido extra, audio y erratas. Desviaciones: (1) `parseVinylColor` recibe los formatos y no solo `formats.text`, porque "Picture Disc" llega en las descripciones y solo cuentan los formatos de vinilo (el CD de un mismo lanzamiento no tiñe el disco); (2) `vinyl_color` guarda el acabado (`clear`, `marbled`, `splatter`, `picture`) o el color liso, y `vinyl_color_hex` el color principal, lo que basta para reconstruirlo (`VinylColor.fromStored`); los colores secundarios del marmoleado o salpicado solo quedan en la etiqueta; (3) tamaño, velocidad y número de discos no se repiten como particularidades: son el formato de la edición (RF-04, "Edición"). Se conectan al guardado y a la ficha en T-31/T-40 y al visor en T-62._

## Fase 3 · Escáner y búsqueda
- [ ] **T-30** Escáner con CameraX + ML Kit (EAN-13/UPC-A/EAN-8, linterna, permisos). [RF-01]
- [ ] **T-31** Flujo código de barras → 0/1/N resultados con selector de ediciones. [RF-02]
- [ ] **T-32** Búsqueda manual por texto y número de catálogo; navegación obra → ediciones. [RF-03]

## Fase 4 · Ficha y listas
- [ ] **T-40** Ficha completa de edición. [RF-04]
- [ ] **T-41** Añadir a Biblioteca/Wishlist con descarga local de imágenes. [RF-05, RF-06, RNF-10]
- [ ] **T-42** Mover Wishlist → Biblioteca. [RF-09]
- [ ] **T-43** Borrar con confirmación y deshacer (Snackbar). [RF-08]

## Fase 5 · Colección
- [ ] **T-50** Pantallas Biblioteca y Wishlist: vista lista, ordenación (artista/año/alfabético), cabeceras de sección, contador, filtro de texto. [RF-07]
- [ ] **T-52** Vista Estantería: `ShelfRow` con baldas de madera, portadas de frente y vinilo asomando en su color. [RF-07, Espec. §5]
- [ ] **T-51** Rendimiento con 2.000 elementos sintéticos (Baseline Profile si hace falta). [RNF-02]

## Fase 6 · Visor 3D
- [ ] **T-60** **Spike**: SceneView/Filament en Compose con un disco y una textura; medir fps en el móvil real. Resultado en ADR-004.
- [ ] **T-61** Escena: funda + vinilo + etiqueta, gestos de giro y zoom. [RF-10]
- [ ] **T-62** Color/picture disc según particularidades; animación de sacar el disco.
- [ ] **T-63** Carga diferida y fallback 2D. [RNF-04]

## Fase 7 · Ajustes
- [ ] **T-71** Pantalla de ajustes (DataStore): orden y vista por defecto, acerca de. [RF-13]

## Fase 8 · Distribución
- [ ] **T-80** APK de release firmado; instrucciones de instalación y actualización (`adb install -r`). [C-03, RNF-11]
- [ ] **T-81** E2E con Maestro del flujo principal.
- [ ] **T-82** Prueba de actualización: instalar la versión N, añadir discos, instalar N+1 → los datos siguen ahí. [RNF-11]

## ⏸️ Aplazadas
- [ ] **T-S1** Resolución del enlace de Spotify vía MusicBrainz. [RF-11]
- [ ] **T-S2** Resolución vía API de Spotify (requiere Premium). [RF-11]
- [ ] **T-S3** Botón "Abrir en Spotify" y caché del resultado. [RF-11]
- [ ] **T-B1** Exportar ZIP e importar (fusionar/reemplazar). [RF-12]
- [ ] **T-B2** Reglas de Auto Backup y verificación de restauración. [RF-12]
