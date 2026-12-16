# 00 · Constitución de BiblioVinilos

> Principios que gobiernan todas las decisiones. Cambiar este documento requiere decisión explícita del propietario del producto.
> Revisión 2 (2026-12-14): solo Android; integración con Spotify aplazada.
> Revisión 3 (2026-12-14): P-05 admite las métricas de uso que ML Kit envía a Google desde el escáner (decisión del propietario, ADR-004).
> Revisión 4 (2026-12-15): el APK se puede pasar a amigos; cada persona usa su propio token de Discogs (decisión del propietario, ADR-006).
> Revisión 5 (2026-12-16): se reactiva el enlace a Spotify, obtenido de MusicBrainz sin la API de Spotify (decisión del propietario, ADR-009).

## Identidad

- **Nombre:** BiblioVinilos (hasta el 2026-12-15, BiblioVinilo; los identificadores internos —paquete `com.bibliovinilo`, nombres de clases y de proyecto— se mantienen)
- **Logo:** diseño propio (ver especificación §5).
- **Identidad visual:** escandinavo pop / optimista; la colección se presenta como una pared de baldas con portadas (especificación §5).
- **Uso:** personal. El APK se puede pasar directamente a amigos, nunca a través de una store; cada persona usa su propio token de Discogs (ADR-006).
- **Propósito:** app móvil personal para indexar los vinilos que tengo (Biblioteca) y los que quiero (Wishlist).

## Directrices no negociables

| ID | Directriz |
|----|-----------|
| C-01 | **No existe creación de usuarios.** Sin registro, sin login, sin cuentas propias de la app, sin perfiles. |
| C-02 | Plataforma: **solo Android**, últimas versiones del sistema operativo. iOS queda fuera del proyecto. |
| C-03 | **Sin despliegue en stores.** Distribución por APK firmado, instalado directamente en dispositivos propios o de amigos. |

## Principios derivados

| ID | Principio | Consecuencia práctica |
|----|-----------|-----------------------|
| P-01 | **Local-first.** Al no haber usuarios, los datos viven en el dispositivo. | Base de datos local; la colección se consulta sin conexión. Sin backend propio. |
| P-02 | **Las actualizaciones no pierden datos.** | Firma del APK siempre con la misma clave (una firma distinta obliga a desinstalar, y desinstalar borra los datos) y migraciones de base de datos sin pérdida. La copia de seguridad queda aplazada por decisión del propietario (RF-12): riesgo aceptado de perder la colección si se pierde el móvil. |
| P-03 | **Degradación elegante.** Ninguna integración externa es crítica para usar la colección. | Si Discogs o MusicBrainz fallan, la app sigue funcionando con lo ya guardado. |
| P-04 | **Fuente de verdad de catálogo externa, copia local propia.** | Al añadir un disco se guarda una instantánea completa de sus datos e imágenes. |
| P-05 | **Privacidad total.** | Sin analítica, sin telemetría, sin publicidad propias. Solo se contacta con las APIs de catálogo. **Excepción aceptada:** las métricas de uso y diagnóstico que ML Kit envía a Google al escanear, que no incluyen las imágenes ni los códigos leídos (ADR-004). |
| P-06 | **La spec crece de forma incremental.** | Cada nueva funcionalidad se añade como requisito nuevo con ID propio; los requisitos aplazados conservan su ID. |
| P-07 | **Respeto a los términos de las APIs.** | Cumplir límites de peticiones, User-Agent identificativo y condiciones de uso de Discogs y MusicBrainz. |
| P-08 | **Los secretos no se versionan ni van en el APK.** | Cada persona introduce su token de Discogs, que se guarda cifrado solo en su móvil (RF-14, ADR-006). `secrets.properties` (ignorado por git) queda solo para desarrollo. |
