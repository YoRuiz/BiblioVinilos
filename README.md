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

## Versión firmada (release)

La versión que se instala y se reparte va firmada con una clave propia, que vive **fuera del repositorio**, en `C:\Users\Ruiz\Claves\BiblioVinilos\bibliovinilos.jks` (alias `bibliovinilos`). Su contraseña no se guarda en ningún archivo: se teclea cada vez.

- **Copia de seguridad de la clave y de su contraseña.** Si se pierde cualquiera de las dos, no se pueden instalar actualizaciones encima: habría que desinstalar, y desinstalar borra la colección.
- **Generar el APK:** `powershell -ExecutionPolicy Bypass -File scripts\release.ps1`. Pide la contraseña, compila, comprueba que no lleva token y muestra la huella SHA-256 del certificado, que debe ser siempre la misma. El APK queda en `app\build\outputs\apk\release\app-release.apk`.
- Sin la contraseña, `assembleRelease` genera un APK sin firmar, que sirve para comprobar que compila pero no se puede instalar.
- La versión de depuración (`com.bibliovinilo.debug`) y la de release (`com.bibliovinilo`) son **apps distintas** en el móvil, cada una con su propia colección.

## Instalar y actualizar

- **Por USB:** con la depuración USB activada en el móvil, `adb install -r app\build\outputs\apk\release\app-release.apk`. El `-r` instala encima de la versión anterior y conserva la colección.
- **Sin ordenador:** copia `app-release.apk` al móvil (cable, Drive, correo…) y ábrelo. Android pedirá permitir «instalar apps desconocidas» a la app desde la que lo abres.
- **Actualizar:** se instala el APK nuevo encima del anterior, de cualquiera de las dos formas. Funciona solo si los dos están firmados con la misma clave (misma huella SHA-256) y el nuevo tiene un `versionCode` mayor.
- **No desinstales** para actualizar: desinstalar borra la Biblioteca, la Wishlist y las portadas guardadas.
