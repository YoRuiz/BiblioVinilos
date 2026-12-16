# 04 · Preguntas abiertas

> Decisiones que conviene cerrar antes o durante la implementación. Al resolver una, se anota la respuesta y la fecha, y se actualiza la spec afectada. Los IDs no se reutilizan.
> Revisión 5 (2026-12-14). No hay preguntas pendientes. Las nuevas dudas que surjan durante la implementación se añaden aquí con el siguiente ID libre (P-14…).

## Pendientes

| ID | Pregunta | Contexto | Afecta a |
|----|----------|----------|----------|

## Resueltas

| ID | Pregunta | Resolución | Fecha |
|----|----------|------------|-------|
| P-01 | Stack | **Android nativo: Kotlin + Jetpack Compose.** | 2026-12-14 |
| P-02 | Plataforma / versión mínima | **iOS fuera del proyecto. Android 12 (API 31) en adelante.** | 2026-12-14 |
| P-03 | ¿Varias copias por edición? | **No. Una sola copia por edición** (R-01). Sin estado de conservación, precio ni ubicación en v1. | 2026-12-14 |
| P-04 | Biblioteca/Wishlist y ediciones | **Ambas listas trabajan con ediciones concretas y admiten cualquier edición** (R-02). Una edición está como mucho en una lista (R-03). Ediciones distintas del mismo álbum son independientes (R-04). | 2026-12-14 |
| P-05 | Ordenar por género/estilo | **Eliminado.** Solo se ordena por artista, por año o alfabéticamente por título. | 2026-12-14 |
| P-06 | Copia de seguridad | **Nada por ahora.** RF-12 aplazado; riesgo de pérdida de datos aceptado. | 2026-12-14 |
| P-07 | ¿Compartir la app? | **Nunca: uso exclusivamente personal.** Se mantiene el token dentro del APK sin proxy. **Revisada el 2026-12-15:** el APK se pasa directamente a amigos (nunca por store) y cada persona pone su propio token (RF-14, ADR-006). | 2026-12-14 |
| P-08 | ¿Cuenta y token de Discogs? | **Sí.** Token personal en `secrets.properties` (no versionado). Recomendación: regenerarlo antes del uso definitivo, porque se ha compartido por chat. **Revisada el 2026-12-15:** ese token queda solo para desarrollo; en la app cada persona pone el suyo (ADR-006). | 2026-12-14 |
| P-09 | ¿Spotify Premium? | **No.** RF-11 aplazado; tareas T-S1…T-S3 en espera. **Revisada el 2026-12-16:** RF-11 se reactiva sin la API de Spotify: el enlace al álbum sale de MusicBrainz y, si no hay, se abre una búsqueda en Spotify con artista y título (ADR-009). | 2026-12-14 |
| P-10 | Logo e identidad visual | **Estilo escandinavo pop/optimista; la biblioteca se inspira en la imagen de referencia** (`specs/design/referencia-biblioteca.png`). Detalle en especificación §5. **Revisada el 2026-12-15:** el logo provisional se sustituye por el diseño propio `specs/design/logo.png`. | 2026-12-14 |
| P-11 | Idiomas | **Solo español.** | 2026-12-14 |
| P-12 | ¿Importar colección desde Discogs? | **No.** Sin integración con la cuenta de Discogs: el token solo se usa para consultar el catálogo y obtener los datos de cada edición. | 2026-12-14 |
| P-13 | Cabeceras al ordenar por año | **Por década** ("Años 70", "Años 2000"); "Sin año" al final. Si más adelante se quiere elegir, iría en Ajustes (RF-13). | 2026-12-14 |

## Ideas para futuras versiones (no comprometidas)
- Copia de seguridad (RF-12).
- Elegir un fondo para el PDF de la Wishlist (RF-15).
- Estado de conservación (Goldmine: M, NM, VG+…), precio de compra y ubicación física.
- Escaneo continuo en tienda: ver al instante si un disco ya lo tienes o está en tu Wishlist.
