# BiblioVinilos — Instrucciones para Claude Code

Este proyecto se desarrolla con **Spec-Driven Development (SDD)**. La especificación manda sobre el código.

## Documentos fuente (leer en este orden)

1. `specs/00-constitucion.md` — principios y directrices no negociables. Nunca se violan.
2. `specs/01-especificacion.md` — QUÉ hace la app (requisitos, historias, criterios de aceptación).
3. `specs/02-plan-tecnico.md` — CÓMO se construye (stack, arquitectura, modelo de datos, integraciones).
4. `specs/03-tareas.md` — orden de implementación por fases, cada tarea trazada a requisitos.
5. `specs/04-preguntas-abiertas.md` — decisiones pendientes. Si una tarea depende de una pregunta abierta, PARA y pregunta.

## Flujo de trabajo obligatorio

1. Antes de implementar, identifica la tarea (`T-xx`) y los requisitos que cubre (`RF-xx`, `RNF-xx`).
2. Si el código necesita algo que no está en la spec, **primero se actualiza la spec** (propón el cambio, espera confirmación) y después se implementa.
3. Cada criterio de aceptación (Gherkin) de un requisito implementado debe tener al menos un test.
4. Al terminar una tarea, márcala como hecha en `specs/03-tareas.md` y anota cualquier desviación.
5. Las decisiones técnicas relevantes se registran como ADR en `specs/adr/NNN-titulo.md`.

## Alcance actual

- **Solo Android.** No generes código, configuración ni dependencias para iOS.
- **Spotify** (RF-11): solo el enlace al álbum vía MusicBrainz, sin la API de Spotify (ADR-009). Nada de cuentas, tokens ni SDK de Spotify.
- **Copia de seguridad aplazada** (RF-12 y tareas T-B*). Ídem.
- **Diseño:** sigue la identidad visual de la especificación §5 y la referencia `specs/design/referencia-biblioteca.png`. Sin colores dinámicos del sistema.

## Convenciones

- Idioma del código: inglés. Idioma de la UI, specs, commits y ADR: español.
- Kotlin idiomático; nada de `!!` salvo justificación en comentario.
- Secretos SOLO en `secrets.properties` (ignorado por git). El token de Discogs de `secrets.properties` es solo de desarrollo (`BuildConfig.DEV_DISCOGS_TOKEN`, vacío en *release*); en la app cada persona pone el suyo, guardado cifrado (ADR-006). Nunca escribas un token en código, specs, logs ni URLs (va en la cabecera `Authorization`).
- Comprueba que `secrets.properties`, `local.properties` y cualquier keystore siguen en `.gitignore` antes de hacer commit.
- Commits: `tipo(ámbito): descripción` — ej. `feat(scanner): lectura EAN-13 [RF-01]`.
