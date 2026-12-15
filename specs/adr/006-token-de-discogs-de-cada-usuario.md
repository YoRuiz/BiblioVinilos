# ADR-006 · Cada persona usa su propio token de Discogs

- **Estado:** aceptado
- **Fecha:** 2026-12-15
- **Requisitos:** RF-14, C-03, P-07, P-08, T-15, T-24, T-33
- **Sustituye en parte a:** ADR-002 (el token ya no va dentro del APK)
- **Afecta a:** constitución (uso, C-03, P-08), especificación RF-14, plan técnico §3.1 y §3.4, README, CLAUDE.md

## Contexto
Hasta ahora el token personal de Discogs del propietario iba dentro del APK (`secrets.properties` → `BuildConfig`), lo que era aceptable porque el APK no se compartía con nadie (C-03, ADR-002).

El propietario decide (2026-12-15) **pasar el APK directamente a amigos**, nunca a través de una store. Con el token dentro del APK, todos sus amigos harían peticiones con la cuenta del propietario y cualquiera podría extraerlo.

Documentación de autenticación de Discogs (consultada el 2026-12-15):
- Toda petición a la API debe ir autenticada.
- El token personal autentica «solo al titular del token» y debe mantenerse privado.
- Para «apps de terceros» recomiendan una clave de aplicación (Consumer Key/Secret) u OAuth, y piden no revelar el Consumer Secret.

## Decisión
- **Cada persona introduce su propio token personal de Discogs** en el primer uso. La app explica cómo obtenerlo con un pequeño tutorial (RF-14).
- El token es **obligatorio en el primer uso** (decisión del propietario): no se entra en la app hasta comprobar con Discogs que es válido.
- El token se guarda **cifrado** con una clave del Android Keystore (AES-GCM) y solo en ese móvil. Nunca aparece en registros ni en URLs; solo viaja a la API de Discogs, en la cabecera `Authorization`.
- La comprobación usa un endpoint de catálogo (búsqueda), nunca los de cuenta (P-12).
- Si Discogs rechaza más tarde el token (401, por ejemplo porque se regeneró), la colección sigue funcionando (P-03) y Buscar pide el token nuevo.
- **El APK final no lleva ningún token.** El token de `secrets.properties` queda solo para desarrollo: la versión de depuración lo propone relleno en la bienvenida y lo usan los tests en vivo.
- El User-Agent sigue llevando el contacto del propietario (`secrets.properties`): MusicBrainz lo pide para poder avisar si la app da problemas. El propietario acepta que ese contacto vaya en el APK que pasa a sus amigos.

### Alternativas descartadas
- **Token del propietario dentro del APK:** todos usarían su cuenta y su límite de peticiones, y el token quedaría expuesto.
- **Clave de aplicación u OAuth:** obligan a meter el Consumer Secret en un APK que se reparte, justo lo que Discogs pide no revelar, y OAuth añadiría un inicio de sesión. La app no tiene servidor donde guardarlo (P-01, ADR-002).

## Consecuencias
- Cada amigo necesita una cuenta gratuita de Discogs. El token es suyo y lo usa en su propio móvil, que es para lo que Discogs lo ofrece; la imagen de cada portada queda bajo la licencia personal de cada uno (ADR-005).
- **Riesgo aceptado:** Discogs orienta el token personal al acceso a la propia cuenta. Aquí cada persona lo usa para consultar el catálogo con su propia app, sin fines comerciales y sin que el token salga de su móvil.
- El primer uso necesita conexión para comprobar el token.
- C-01 no cambia: poner el token de Discogs no crea ninguna cuenta en la app.
- Si se reinstala la app o se restaura una copia del sistema en otro móvil, la clave del Keystore no viaja: la app pedirá el token otra vez.
