# ADR-003 · Integración con Spotify aplazada

- **Estado:** sustituido por ADR-009 (2026-12-16)
- **Fecha:** 2026-12-14
- **Requisitos:** RF-11, T-S1…T-S3

## Contexto
El tier Personal de la API de Spotify exige que el propietario tenga Spotify Premium, y no se dispone de él (P-09).

## Decisión
RF-11 queda fuera de v1. No se añade código, dependencias ni secretos de Spotify. La ficha (RF-04) reserva espacio en el diseño para el futuro botón, sin mostrarlo.

## Consecuencias
- Cuando se retome: primero la vía de relaciones de URL de MusicBrainz (sin API de Spotify), con un adaptador `SpotifyLinkResolver` y una migración de Room que añada `spotify_url`, `spotify_kind` y `spotify_checked_at` a `release`.
- Los puertos y adaptadores del catálogo permiten añadirlo sin tocar pantallas.
