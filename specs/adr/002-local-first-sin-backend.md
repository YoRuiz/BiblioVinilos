# ADR-002 · Local-first sin backend propio

- **Estado:** aceptado
- **Fecha:** 2026-12-14
- **Requisitos:** C-01, P-01, P-04, P-05, P-08, RNF-01, RNF-10

## Contexto
No hay usuarios ni cuentas (C-01) y la app es de uso exclusivamente personal (P-07 en preguntas abiertas).

## Decisión
- Todos los datos viven en el dispositivo: Room para la colección, DataStore para los ajustes y `filesDir` para las imágenes.
- Al añadir un disco se guarda una instantánea completa de la edición e imágenes (P-04).
- La app solo contacta con las APIs de catálogo (Discogs, MusicBrainz/Cover Art Archive), sin backend ni proxy. El token de Discogs va dentro del APK, leído de `secrets.properties` (no versionado) mediante el Secrets Gradle Plugin → `BuildConfig`.

## Consecuencias
- La colección funciona sin conexión (RNF-01).
- Sin copia de seguridad (RF-12 aplazado): perder el móvil implica perder la colección (riesgo aceptado, P-02).
- El token es extraíble del APK; aceptable porque el APK no se comparte (C-03). **Sustituido por ADR-006 (2026-12-15):** el APK ya no lleva token; cada persona pone el suyo.
