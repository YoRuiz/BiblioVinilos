# ADR-009 · Enlace a Spotify vía MusicBrainz, sin la API de Spotify

- **Estado:** aceptado
- **Fecha:** 2026-12-16
- **Requisitos:** RF-11, RF-04, RNF-11
- **Sustituye a:** ADR-003

## Contexto
El propietario solo quiere poder ir al álbum en Spotify desde la ficha; si se puede reproducir o no depende de la cuenta de cada persona.
La documentación de Spotify (revisada el 2026-12-16) mantiene que el nivel Personal de su Web API exige Spotify Premium al propietario de la app y solo admite a 5 personas más; el nivel Business exige una empresa verificada. No se dispone de Premium (P-09) y el APK se pasa a amigos (ADR-006).
MusicBrainz, que la app ya usa como catálogo de respaldo, guarda enlaces de Spotify en muchas ediciones. En una prueba con 9 álbumes conocidos, 6 tenían enlace al álbum.

## Decisión
- El enlace al álbum se obtiene de MusicBrainz (plan técnico §3.3). No se usa la API ni el SDK de Spotify: sin cuentas, tokens ni secretos.
- Si no hay enlace, el botón abre una búsqueda en Spotify con artista y título (decisión del propietario, 2026-12-16), en lugar de ocultarlo.
- Se quita el paso intermedio de «enlace al artista» de la versión aplazada de RF-11.
- El resultado se guarda con la edición (migración de Room 1 → 2) y se reintenta a los 30 días si no se encontró.
- **Icono (2026-12-16):** en la ficha el enlace es el icono oficial de Spotify (descargado de developer.spotify.com, `res/drawable/ic_spotify.xml`, trazado sin modificar) en su verde `#1ED760`. Sus normas de marca no permiten cambiarle el color; el propietario prefiere el verde al monocromo, aunque las normas lo recomiendan sobre fondo blanco o negro y la app usa crema y marrón.

## Consecuencias
- Cada ficha nueva hace unas pocas consultas a MusicBrainz (1 por segundo), una sola vez por edición guardada.
- Los álbumes que MusicBrainz no enlaza quedan a un toque más (la búsqueda). Si alguien añade el enlace en MusicBrainz, aparece en el reintento.
- Se envían a MusicBrainz el id de Discogs, el código de barras, el artista y el título de la edición: los mismos datos de catálogo que ya se consultan, nada personal.
