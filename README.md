# BiblioVinilos

App Android para catalogar los vinilos que tengo (Biblioteca) y los que quiero (Wishlist). Se desarrolla con Spec-Driven Development: la especificación está en [`specs/`](specs/) y manda sobre el código.

## Fuentes de datos

Los datos de las ediciones vienen de Discogs y, como respaldo, de MusicBrainz y Cover Art Archive.

This application uses Discogs’ API but is not affiliated with, sponsored or endorsed by Discogs. ‘Discogs’ is a trademark of Zink Media, LLC.

(Esta aplicación usa la API de Discogs, pero no está afiliada a Discogs ni patrocinada o respaldada por ella. «Discogs» es una marca de Zink Media, LLC.)

## Token de Discogs

Al abrir la app por primera vez se pide tu propio token personal de Discogs:

1. Entra en [discogs.com](https://www.discogs.com) con tu cuenta (o crea una gratis).
2. Ve a [Ajustes → Desarrolladores](https://www.discogs.com/settings/developers).
3. Pulsa «Generate new token» y cópialo.
4. Pégalo en la app y pulsa «Empezar».

El token se guarda cifrado solo en tu móvil y solo se envía a Discogs. El APK no lleva ningún token.

## Compilar

Necesita un `secrets.properties` (no versionado) con `USER_AGENT` y, para desarrollo, `DISCOGS_TOKEN`: la versión de depuración lo propone relleno en la bienvenida y lo usan los tests en vivo. La versión *release* nunca lo incluye. Sin el archivo compila con valores vacíos (`secrets.defaults.properties`).
