# ADR-001 · Stack nativo Android (Kotlin + Jetpack Compose)

- **Estado:** aceptado
- **Fecha:** 2026-12-14
- **Requisitos:** C-02, P-01 (preguntas abiertas), RNF-02, RNF-04, RNF-12

## Contexto
La app es solo para Android (C-02). Un framework multiplataforma ya no aporta su ventaja principal y añade capas sobre cámara (RF-01) y 3D (RF-10), las partes más exigentes.

## Decisión
Android nativo: Kotlin, Jetpack Compose + Material 3 con tema propio, Navigation Compose con rutas tipadas (kotlinx.serialization), Hilt, Room (KSP), Coroutines/Flow. Build con Gradle Kotlin DSL y version catalog.

Versiones iniciales (T-00): AGP 9.5.3 (Kotlin integrado en AGP), Gradle 9.6.1, Kotlin 2.4.21, KSP 2.3.15, Compose BOM 2026.12.00, Hilt 2.61, Room 2.8.5, Navigation 2.10.2. `minSdk` 31, `targetSdk` 37, `compileSdk` 37.2 (lo exigen las librerías de Compose actuales).

Se usa Room 2.x (estable) y no Room 3 (aún en alfa).

## Consecuencias
- Acceso directo a CameraX, ML Kit y Filament sin puentes.
- Se descarta la configuración `.env`/Expo heredada (`.env.example`): los secretos van en `secrets.properties` (ADR-002 / P-08).
