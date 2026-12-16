# 02 · Plan técnico — BiblioVinilos v1

> CÓMO se construye. Las elecciones marcadas como **[Propuesta]** deben confirmarse (ver `04-preguntas-abiertas.md`) y registrarse como ADR.
> Revisión 4 (2026-12-14): todas las preguntas resueltas. Sin ordenación por género (P-05), sin copia de seguridad (P-06), uso solo personal (P-07), identidad escandinavo pop (P-10), solo español (P-11).

## 1. Stack — Android nativo (confirmado, P-01)

Al quedar fuera iOS desaparece la principal ventaja de un framework multiplataforma. El stack nativo da mejor rendimiento en cámara y 3D, menos dependencias y herramientas oficiales.

- `minSdk = 31` (Android 12), `targetSdk` y `compileSdk` = último estable.

| Capa | Elección |
|------|----------|
| Lenguaje | Kotlin |
| UI | Jetpack Compose + Material 3 con **tema propio** (paleta fija de la especificación §5, sin colores dinámicos) y fuente DM Sans incluida |
| Navegación | Navigation Compose (rutas tipadas) |
| Arquitectura de presentación | MVVM + UDF: `ViewModel` + `StateFlow` |
| Inyección de dependencias | Hilt |
| Asincronía | Coroutines + Flow |
| Escáner | CameraX + ML Kit Barcode Scanning (**modelo empaquetado**: funciona sin depender de Google Play Services). ML Kit envía a Google métricas de uso sin opción de desactivarlas; aceptado en P-05 (ADR-004). Autozoom desactivado. |
| Base de datos | Room (SQLite) con migraciones exportadas y testeadas |
| Red | Retrofit + OkHttp + kotlinx.serialization |
| Imágenes | Coil |
| 3D | SceneView 4.79.0 (motor Filament 1.77.3), `RenderQuality.Performance`. Validado en el spike T-60 (ADR-007). |
| Tests | JUnit, Turbine (Flows), MockWebServer, tests de migración de Room, Compose UI Test; Maestro para E2E |
| Calidad | ktlint o detekt, Android Lint |
| Build | Gradle (Kotlin DSL) + version catalog (`libs.versions.toml`) |

Requisito del entorno: Android Studio en el PC de desarrollo (incluye SDK y emulador) y un móvil Android con depuración USB.

## 2. Arquitectura (por capas + por funcionalidad)

```
app/src/main/java/.../bibliovinilo/
  domain/                 # Modelos y reglas puras (sin Android): ordenación, normalización, particularidades
  data/
    db/                   # Room: entidades, DAOs, migraciones
    catalog/              # Puerto CatalogProvider + adaptadores
      discogs/
      musicbrainz/
    images/               # Descarga y almacenamiento local de portadas
    repository/           # ReleaseRepository, CollectionRepository
  feature/
    scanner/  search/  library/  wishlist/  releasedetail/  viewer3d/  settings/
  ui/                     # Tema, componentes comunes, strings
```

Principio: **puertos y adaptadores** para las fuentes externas. La UI solo conoce interfaces; añadir otra fuente (o Spotify en el futuro) no toca las pantallas (P-06).

```kotlin
interface CatalogProvider {
    suspend fun searchByBarcode(code: String): List<ReleaseSummary>
    suspend fun searchByText(query: String, catno: String? = null): List<ReleaseSummary>
    suspend fun getRelease(externalId: String): ReleaseDetail
}
```

## 3. Integraciones externas

### 3.1 Discogs — catálogo principal
- Mejor fuente para ediciones de vinilo y particularidades (`formats[].descriptions`, `formats[].text` para colores, `identifiers` para matriz, `images` con portada y etiquetas).
- **Toda petición va autenticada** con el token personal de quien usa la app (RF-14, ADR-006): cabecera `Authorization: Discogs token=<token>` (nunca en la URL).
- El token lo introduce cada persona en la bienvenida y se guarda cifrado en el dispositivo (§3.4). El APK final no lleva ninguno.
- Solo en la versión de depuración: `secrets.properties` → `BuildConfig.DEV_DISCOGS_TOKEN` propone un token relleno y lo usan los tests en vivo. En *release* ese campo está vacío. `secrets.properties` está en `.gitignore`; `secrets.defaults.properties` (versionado) lleva valores vacíos para que el proyecto compile sin él.
- Límite: **60 peticiones/minuto** → interceptor de OkHttp con limitador local y reintento con espera ante 429.
- **User-Agent obligatorio e identificativo**, p. ej. `BiblioVinilos/1.0 +contacto` (también en `secrets.properties`).
- Las URLs de imagen vienen **firmadas**: usarlas tal cual; descargar y guardar la imagen localmente al añadir el disco (RNF-10).
- Endpoints: `GET /database/search?barcode=…&type=release&format=Vinyl`, `GET /database/search?q=…`, `GET /releases/{id}`, `GET /masters/{id}/versions`.
- **Solo endpoints de base de datos (catálogo).** El token sirve para autenticar las consultas; no se usan endpoints de usuario (`/users/…/collection`, `/users/…/wants`, identidad, marketplace) (P-12).
- Términos de uso de la API (revisados el 2026-12-14, ADR-005): los datos de texto son CC0; las imágenes son de uso restringido (personal, no comercial, sin transferirlas). Se guardan solo las portadas de las ediciones que están en las listas y se borran al quitarlas. Atribución obligatoria: "Data provided by Discogs" enlazado junto a los datos y aviso de no afiliación en el README / «Acerca de».

### 3.2 MusicBrainz + Cover Art Archive — respaldo
- Sin autenticación; límite ~1 petición/segundo con User-Agent identificativo.
- `GET /ws/2/release?query=barcode:{ean}&fmt=json`; portadas desde Cover Art Archive.

### 3.3 Spotify — enlace vía MusicBrainz (ADR-009)
- **Sin API de Spotify:** su nivel Personal exige Premium al propietario y el Business, ser empresa (documentación revisada el 2026-12-16). Sin cuentas, tokens ni secretos de Spotify.
- Puerto `SpotifyLinkResolver` (dominio) y adaptador sobre la API de MusicBrainz que ya usa el catálogo (mismo cliente, User-Agent y límite de 1 petición/s):
  - Álbum (release group): de la propia edición si es de MusicBrainz; si es de Discogs, `GET /ws/2/url?resource=https://www.discogs.com/master/{id}` y, si no, `…/release/{id}` (`inc=release-group-rels+release-rels`; 404 = nada enlazado); si no, `GET /ws/2/release?query=barcode:{ean}`; si no, `GET /ws/2/release-group?query=…` por artista y título con coincidencia fiable.
  - Enlace: `GET /ws/2/release?release-group={id}&inc=url-rels` (hasta 3 páginas de 100) y la primera URL `open.spotify.com/album/…`.
- Búsqueda de respaldo: `https://open.spotify.com/search/{artista título}`. Ambas URLs se abren con un `Intent` de Android: la app de Spotify las recoge si está instalada; si no, el navegador.
- Migración de Room 1 → 2 que añade a `release`: `spotify_album_url` (texto, nulo si no se encontró) y `spotify_checked_at` (fecha de la última búsqueda, nula si nunca). Test de migración (RNF-11).

### 3.4 Seguridad del token (ADR-006)
- Cada persona introduce su token en la bienvenida (RF-14). Antes de guardarlo se comprueba con una búsqueda ligera en el catálogo: 200 → válido; 401 → no válido; sin respuesta → falta conexión.
- Se guarda cifrado con AES-GCM y una clave del Android Keystore (no exportable) en unas `SharedPreferences` propias. Si no se puede descifrar (otra instalación, copia restaurada en otro móvil), se pide de nuevo.
- El interceptor de Discogs lee el token guardado en cada petición y solo lo envía a `api.discogs.com`. Si la API responde 401 con ese token, se marca como rechazado y Buscar pide uno nuevo; la colección no se bloquea (P-03).
- El token nunca se registra en logs ni aparece en URLs o mensajes de error.
- El token del propietario se compartió por chat al definir el proyecto: conviene **regenerarlo** en Discogs (Ajustes → Desarrolladores) y actualizar `secrets.properties`.

## 4. Modelo de datos (Room)

```sql
-- Instantánea de una edición tal como se obtuvo del catálogo
release (
  id                TEXT PRIMARY KEY,          -- uuid local
  source            TEXT NOT NULL,             -- 'discogs' | 'musicbrainz'
  external_id       TEXT NOT NULL,
  master_id         TEXT,
  title             TEXT NOT NULL,
  artist_display    TEXT NOT NULL,             -- "Pink Floyd"
  artist_sort       TEXT NOT NULL,             -- "pink floyd" / "beatles, the"
  is_various        INTEGER NOT NULL DEFAULT 0,
  year              INTEGER,                   -- año de la edición
  original_year     INTEGER,                   -- año del master
  country           TEXT,
  labels_json       TEXT,                      -- [{name, catno}]
  barcodes_json     TEXT,
  format_json       TEXT,                      -- tamaño, rpm, nº discos, descripciones
  vinyl_color       TEXT,                      -- normalizado: black|red|clear|marbled|picture|...
  vinyl_color_hex   TEXT,                      -- para el visor 3D
  particularities_json TEXT,                   -- "180 g", "Gatefold", "Limitada (n.º 123/500)"
  title_sort        TEXT NOT NULL,             -- título normalizado para el orden alfabético
  genres_json       TEXT,
  styles_json       TEXT,
  tracklist_json    TEXT,
  credits_json      TEXT,
  notes             TEXT,
  cover_local_path  TEXT,
  label_image_local_path TEXT,
  images_json       TEXT,
  raw_json          TEXT,                      -- respuesta original (re-procesable)
  fetched_at        INTEGER NOT NULL,
  UNIQUE (source, external_id)
);

-- Géneros y estilos solo se muestran en la ficha (no se ordena por ellos, P-05): van en release.genres_json / styles_json.

collection_item (
  id            TEXT PRIMARY KEY,
  release_id    TEXT NOT NULL REFERENCES release(id),
  list          TEXT NOT NULL CHECK (list IN ('library','wishlist')),
  added_at      INTEGER NOT NULL,
  moved_to_library_at INTEGER,
  note          TEXT,
  UNIQUE (release_id)   -- R-01 + R-03: una sola copia y en una sola lista
);
-- R-04: ediciones distintas del mismo master son filas de release distintas → pueden estar en listas distintas.
```

- Ajustes de usuario en **DataStore** (no en la base de datos).
- Migraciones de Room exportadas (`exportSchema = true`) y con test, para cumplir RNF-11.

Reglas de dominio (módulo `domain`, Kotlin puro, con tests unitarios):
- `titleSortKey()`: mismas reglas de normalización y artículos que el artista, aplicadas al título.
- Comparadores de colección: por artista (desempate año ↑, título), por año asc/desc (desempate artista, título), alfabético por título (desempate artista).
- `artistSortKey()`: minúsculas, sin acentos, mueve artículos iniciales (The, A, An, El, La, Los, Las, Les, Die…) al final; quita sufijos de desambiguación de Discogs ("Nirvana (2)").
- `extractParticularities(formats, notes)`: mapea descripciones de Discogs a etiquetas legibles en español.
- `parseVinylColor(formats.text)`: texto libre → color normalizado + hex.

## 5. Visor 3D (RF-10)
- Geometría procedural: cilindro fino para el disco, *normal map* generado para los surcos, disco para la etiqueta, caja fina para la funda.
- Materiales: color/transparencia según `vinyl_color`; picture disc usa la imagen como textura.
- Texturas desde archivos locales (funciona sin conexión).
- Carga diferida del visor para no penalizar la apertura de la ficha; texturas limitadas a 1024 px.
- Fallback 2D si falla la inicialización del motor 3D.
- Texturas de tamaño fijo que viven lo que el visor y se reescriben con `setBitmap`; se destruyen después de los materiales (ADR-007).
- La cara del vinilo se dibuja con la misma función que la estantería (`drawVinylFace`), transparente fuera del disco.

## 6. Identidad visual en código (especificación §5)
- `ui/theme`: `ColorScheme` claro y oscuro construidos con la paleta fija; `Typography` con DM Sans; `Shapes` con esquinas generosas.
- Componente `ShelfRow`: balda de madera (gradiente + sombra cálida) sobre la que se colocan las portadas; el vinilo asoma por el lateral con el color de `vinyl_color_hex` (o la imagen en picture disc).
- Microanimaciones con `spring` de rebote ligero al añadir o mover discos.
- Icono adaptativo y splash con el logo (`specs/design/logo.png`, especificación §5), como PNG grande en `drawable-nodpi` para que se vea nítido también en el splash.

## 6 bis. Copia de seguridad — ⏸️ aplazada (RF-12, P-06)
- No se implementa exportación/importación ni se configuran reglas de Auto Backup. Se deja el `allowBackup` por defecto de la plantilla, sin verificar la restauración.
- El modelo y los repositorios no deben impedir añadirla después (todo el estado está en Room + archivos de portada en `filesDir`).

## 7. Distribución (sin store)
- **APK firmado** de *release* con un *keystore* propio, instalado por USB (`adb install -r`) o copiando el APK al móvil.
- El *keystore* y sus contraseñas se guardan **fuera del repositorio** y con copia de seguridad: si se pierde, no se pueden instalar actualizaciones sin desinstalar, y desinstalar borra la colección (P-02).
- Dónde (T-03, decidido el 2026-12-15): `C:\Users\Ruiz\Claves\BiblioVinilos\bibliovinilos.jks`, alias `bibliovinilos`, PKCS12. La contraseña no se guarda en ningún archivo: `scripts/release.ps1` la pide, la pasa a Gradle solo por las variables de entorno `BIBLIOVINILOS_KEYSTORE` y `BIBLIOVINILOS_KEYSTORE_PASSWORD` durante esa compilación (sin demonio ni cachés de Gradle, que podrían guardar la configuración de firma en disco) y verifica la firma con `apksigner`. Sin esas variables, el *release* sale sin firmar.
- *Build types:* `debug` (con sufijo `.debug` en el applicationId para convivir con la versión de uso) y `release` (R8 activado).

## 8. Estrategia de pruebas
- Unitarias: todo `domain` (ordenación, normalización, particularidades, color).
- Integración: adaptadores de catálogo con MockWebServer y respuestas grabadas (fixtures JSON); nunca contra la red en CI.
- Room: tests de DAO y de cada migración.
- UI: Compose UI Test para listas y ficha.
- E2E (Maestro): buscar → elegir edición → añadir a wishlist → mover a biblioteca → borrar.
- Manual en dispositivo real: cámara y 3D.
