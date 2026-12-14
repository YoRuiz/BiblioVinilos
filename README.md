# BiblioVinilo

App Android de uso personal para catalogar los vinilos que tengo (Biblioteca) y los que quiero (Wishlist). Se desarrolla con Spec-Driven Development: la especificación está en [`specs/`](specs/) y manda sobre el código.

## Fuentes de datos

Los datos de las ediciones vienen de Discogs y, como respaldo, de MusicBrainz y Cover Art Archive.

This application uses Discogs’ API but is not affiliated with, sponsored or endorsed by Discogs. ‘Discogs’ is a trademark of Zink Media, LLC.

(Esta aplicación usa la API de Discogs, pero no está afiliada a Discogs ni patrocinada o respaldada por ella. «Discogs» es una marca de Zink Media, LLC.)

## Compilar

Necesita un `secrets.properties` (no versionado) con `DISCOGS_TOKEN` y `USER_AGENT`; sin él compila con valores vacíos (`secrets.defaults.properties`).
