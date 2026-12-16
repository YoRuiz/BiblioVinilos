# 01 · Especificación funcional — BiblioVinilos v1

> QUÉ hace la app. No contiene decisiones técnicas (ver `02-plan-tecnico.md`).
> Estado: **v1.0** — todas las preguntas abiertas resueltas (2026-12-14). Aplazado: RF-12 (copia de seguridad). RF-11 (Spotify) reactivado el 2026-12-16 por la vía MusicBrainz (ADR-009).
> Revisión 2026-12-15: RF-10 (el visor se abre con «Ver en 3D» desde la ficha de un disco guardado; disco en 2D si el móvil no puede con el 3D); RF-14 (token de Discogs de cada usuario, ADR-006); RNF-02 ajustado a 100–200 discos; logo definitivo (§5); la app pasa a llamarse BiblioVinilos, como en la etiqueta del logo; RF-07: la barra inferior vuelve a la lista; RF-08: borrar desde la ficha; RF-10: varios discos en el visor; RF-13: Ajustes concretado; RF-15: exportar la Wishlist a PDF.

## 0. Reglas de colección (resueltas en P-03/P-04)

- **R-01** Se guarda como máximo **una copia por edición**. No hay copias múltiples.
- **R-02** Biblioteca y Wishlist trabajan **siempre con ediciones concretas**; en ambas se puede añadir cualquier edición. No existe Wishlist a nivel de obra ("cualquier edición").
- **R-03** Una misma edición está, como mucho, en **una** de las dos listas.
- **R-04** Distintas ediciones del mismo álbum son independientes: se puede tener una en la Biblioteca y otra en la Wishlist (p. ej. la original y una reedición en color).

## 1. Glosario

| Término | Definición |
|---------|------------|
| **Edición (release)** | Una publicación concreta de un disco: país, sello, número de catálogo, año, prensaje, color de vinilo, etc. Es la unidad que se guarda. |
| **Obra (master)** | Agrupa todas las ediciones de un mismo álbum. |
| **EAN / código de barras** | Código impreso en la funda (EAN-13 en Europa, UPC-A en EE. UU.). **No es único**: varias ediciones pueden compartirlo y muchos vinilos anteriores a ~1980 no tienen. |
| **Biblioteca** | Lista de ediciones que el usuario tiene. |
| **Wishlist** | Lista de ediciones que el usuario quiere. |
| **Particularidades** | Características especiales de la edición: color/vinilo marmoleado, gramaje (180 g), edición limitada/numerada, gatefold, picture disc, reedición, remasterización, velocidad (33/45 rpm), tamaño (7"/10"/12"), número de discos, insertos, etc. |

## 2. Actores

- **Propietario** (único usuario, sin identidad en la app).
- **Servicios externos:** catálogo musical (Discogs como principal, MusicBrainz como respaldo).

## 3. Historias de usuario y requisitos funcionales

### RF-01 · Escanear código de barras
**Como** coleccionista **quiero** escanear el código de barras de un vinilo **para** encontrarlo sin teclear.

- Formatos soportados: EAN-13, UPC-A (y EAN-8 si aparece).
- Se solicita permiso de cámara la primera vez, explicando para qué.
- Linterna activable para tiendas/estanterías con poca luz.
- Vibración/sonido al detectar.

```gherkin
Escenario: Lectura correcta
  Dado que concedí permiso de cámara
  Cuando apunto a un código EAN-13 válido
  Entonces la app lo detecta en menos de 2 s y lanza la búsqueda (RF-02)

Escenario: Permiso denegado
  Dado que denegué el permiso de cámara
  Cuando abro el escáner
  Entonces veo un mensaje explicativo, un acceso a Ajustes del sistema y la opción de búsqueda manual (RF-03)
```

### RF-02 · Buscar edición por código de barras
- Se consulta el catálogo principal; si no hay resultados, el de respaldo.
- **0 resultados:** ofrecer búsqueda manual prellenada con el código.
- **1 resultado:** ir directamente a la ficha (RF-04).
- **Varios resultados:** mostrar lista de ediciones candidatas con miniatura, país, año, sello, nº de catálogo y particularidades destacadas (p. ej. color) para que el usuario elija.

```gherkin
Escenario: Código compartido por varias ediciones
  Dado un EAN que corresponde a 3 ediciones
  Cuando lo escaneo
  Entonces veo las 3 ediciones diferenciadas por país, año, sello y particularidades
  Y al elegir una se abre su ficha
```

### RF-03 · Búsqueda manual
- Por texto libre (artista, título) y por número de catálogo.
- Filtrado a formato vinilo por defecto.
- Desde el resultado de una obra se puede navegar a sus ediciones.

### RF-04 · Ficha completa de la edición
Mostrar toda la información disponible:

- **Disco:** artista(s), título, portada (y contraportada/galería si existe), año de la edición y año original, géneros y estilos, lista de canciones con duraciones y caras (A1, A2, B1…), créditos.
- **Edición:** país, sello(s), nº de catálogo, código(s) de barras, formato (LP/EP/single, 7"/10"/12", rpm, nº de discos).
- **Particularidades:** color de vinilo, gramaje, limitada/numerada, gatefold, picture disc, reedición/remaster, insertos, notas de la edición, identificadores de matriz.
- **Fila de acciones** debajo de «Data provided by Discogs» (revisión 2026-12-16, decisión del propietario): solo iconos, uno detrás de otro, sin fondo. Si no se dice otro color, en el gris de los iconos inactivos de la barra inferior. Los de «añadir» son el mismo icono con un «+» pequeño en la esquina inferior derecha.
  | Estado | Iconos, de izquierda a derecha |
  |--------|-------------------------------|
  | **A** · En la Biblioteca | Biblioteca en **verde** (indica dónde está) · Papelera |
  | **B** · En la Wishlist | Wishlist en **rosa** (indica dónde está) · Añadir a la biblioteca · Papelera |
  | **C** · En ninguna lista | Añadir a la biblioteca · Añadir a la wishlist |
  - En los tres estados, a la derecha de la misma fila, el icono de Spotify (RF-11).
  - Los iconos de color solo indican la lista; no hacen nada al pulsarlos. Cada icono lleva su nombre para el lector de pantalla y lo muestra al mantenerlo pulsado.
  - La fila sigue el estado al momento: si se borra el disco desde la ficha, pasa al estado C; si se añade, al A o al B.
- Enlace "Ver en Discogs/MusicBrainz" (fuente de los datos).
- Si los datos vienen de Discogs, aviso "Data provided by Discogs" enlazado a la página de la edición en discogs.com (términos de la API, ADR-005).
- Icono de Spotify en la fila de acciones (RF-11).

### RF-05 · Añadir a la Biblioteca
```gherkin
Escenario: Añadir edición nueva
  Dada la ficha de una edición que no está en ninguna lista
  Cuando pulso el icono "Añadir a la biblioteca"
  Entonces se guarda localmente con todos sus datos e imágenes
  Y la ficha muestra el icono de la biblioteca en verde (estado A)

Escenario: La edición está en la Wishlist
  Dada una edición que está en mi Wishlist
  Cuando pulso el icono "Añadir a la biblioteca"
  Entonces se ejecuta RF-09 (mover de Wishlist a Biblioteca)

Escenario: La edición ya está en la Biblioteca
  Dada una edición que ya está en mi Biblioteca
  Cuando abro su ficha
  Entonces no se ofrece "Añadir a la biblioteca" (R-01)
```

### RF-06 · Añadir a la Wishlist
- Igual que RF-05 pero a la Wishlist.
- Si la edición ya está en la Biblioteca, avisar ("Ya lo tienes") y no añadir (R-03).
- Si la edición ya está en la Wishlist, no se ofrece añadirla de nuevo (R-01).

### RF-07 · Ver colección ordenada
Pantallas independientes para Biblioteca y Wishlist con:

- **Ordenación (solo estos tres criterios, P-05):**
  | Criterio | Orden principal | Desempate |
  |----------|-----------------|-----------|
  | Por artista | A-Z ignorando artículos iniciales ("The", "Los", "Les"…) | año ↑, luego título |
  | Por año | año de la edición, ascendente o descendente | artista, luego título |
  | Alfabético | título del disco A-Z ignorando artículos iniciales | artista |
- No se ordena ni agrupa por género ni estilo (los géneros siguen visibles en la ficha, RF-04).
- **Agrupación** con cabeceras de sección según el criterio (letra del artista, década —"Años 70"— al ordenar por año, letra del título; P-13).
- **Vistas:**
  - **Estantería** (por defecto): portadas de frente sobre baldas de madera clara, con el vinilo asomando por el lateral de la funda en su color real (ver §5 Identidad visual).
  - **Lista compacta**: miniatura + artista + título + año.
- **Búsqueda/filtrado** dentro de la colección por texto.
- Contador total de discos.
- Disponible **sin conexión**.
- Al pulsar Biblioteca o Wishlist en la barra inferior se vuelve siempre a la lista, aunque se dejara una ficha abierta; la lista conserva orden, vista y filtro.

Reglas:
- Recopilatorios "Varios artistas" se ordenan bajo "Varios".
- Si falta el año, se agrupa en "Sin año" al final.

### RF-08 · Borrar
- Borrar de la Biblioteca y de la Wishlist de forma independiente.
- Confirmación antes de borrar, con opción "Deshacer" durante unos segundos.
- Borrar de una lista no afecta a la otra.
- Se borra desde la ficha del disco, con el icono de la papelera de su fila de acciones (RF-04), y también desde las listas (mantener pulsado en la estantería, deslizar a la izquierda en la lista).

```gherkin
Escenario: Borrar un disco desde su ficha
  Dado un disco de mi Biblioteca
  Cuando abro su ficha y pulso la papelera
  Y confirmo
  Entonces deja de estar en mi Biblioteca
  Y la ficha pasa al estado C: "Añadir a la biblioteca" y "Añadir a la wishlist"
  Y veo un aviso con "Deshacer"

Escenario: Deshacer desde la ficha
  Dado que acabo de borrar un disco de mi Wishlist desde su ficha
  Cuando pulso "Deshacer"
  Entonces el disco vuelve a mi Wishlist

Escenario: Cancelar
  Dado un disco de mi Wishlist
  Cuando pulso "Borrar de la wishlist" y cancelo
  Entonces sigue en mi Wishlist
```

### RF-09 · Mover de Wishlist a Biblioteca
```gherkin
Escenario: Lo he comprado
  Dada una edición en mi Wishlist
  Cuando pulso "Lo tengo" (o deslizo)
  Entonces desaparece de la Wishlist
  Y aparece en la Biblioteca conservando sus datos y su fecha de alta original en la wishlist
  Y queda registrada la fecha de paso a la Biblioteca
```

### RF-10 · Visor 3D del disco
En la ficha de un disco guardado en la Biblioteca o la Wishlist, el botón **«Ver en 3D»** (sobre la portada) abre el visor a pantalla completa; se vuelve a la ficha con atrás. Las ediciones que no están en ninguna lista no lo muestran. El visor usa los datos y la portada guardados en el móvil, así que funciona sin conexión.

- Escena 3D con la **funda** (portada como textura) y el **vinilo** (disco con surcos y etiqueta central).
- El vinilo refleja sus particularidades cuando se conozcan: **color** (negro por defecto, color/transparente/marmoleado si la edición lo indica), picture disc (la imagen como textura del disco).
- Etiqueta central: imagen de la etiqueta si el catálogo la proporciona; si no, recorte de la portada o etiqueta genérica con artista y título.
- Interacción: girar con el dedo, zoom con pellizco, animación de sacar el vinilo de la funda, giro del disco.
- **Varios discos:** si la edición tiene más de un vinilo (p. ej. un doble LP), salen todos de la funda, escalonados, con el mismo color; se dibujan hasta 4 (una caja con más muestra 4). La funda es más gruesa cuantos más discos lleva.
- Si el dispositivo no soporta la escena 3D, mostrar portada en 2D sin bloquear la ficha.

```gherkin
Escenario: Ver un disco guardado en 3D
  Dado un disco de mi Biblioteca
  Cuando abro su ficha y pulso "Ver en 3D"
  Entonces veo la funda con su portada y el vinilo con su color
  Y puedo girarlo arrastrando y ampliarlo pellizcando
  Y con atrás vuelvo a la ficha

Escenario: Doble LP
  Dado un disco guardado cuyo formato es "2 × Vinyl, LP"
  Cuando abro su visor 3D
  Entonces salen dos vinilos de la funda, escalonados

Escenario: Edición sin guardar
  Dada la ficha de una edición que no está en ninguna lista
  Entonces no aparece "Ver en 3D"

Escenario: Sin conexión
  Dado un disco de mi Wishlist y el móvil sin conexión
  Cuando abro su visor 3D
  Entonces veo su portada, guardada en el móvil

Escenario: Disco sin portada
  Dado un disco guardado sin portada
  Cuando abro su visor 3D
  Entonces la etiqueta central muestra el artista y el título

Escenario: Móvil que no puede con el 3D
  Dado un móvil que no puede mostrar la escena 3D
  Cuando abro el visor de un disco guardado
  Entonces veo la funda y el vinilo en 2D
  Y un aviso de que en este móvil no hay vista 3D
```

### RF-11 · Enlace a Spotify
> Revisión 2026-12-16: reactivado. El enlace sale de MusicBrainz, sin la API de Spotify (que exige Premium al propietario), ADR-009. Solo interesa llegar al álbum; que se pueda reproducir depende de la cuenta de Spotify de cada persona, y la app no lo comprueba.

- La ficha (RF-04) muestra siempre el **icono de Spotify** a la derecha de su fila de acciones, con el nombre «Abrir en Spotify» para el lector de pantalla.
  - Es el icono oficial de Spotify en su verde (`#1ED760`), sin modificar, como piden sus normas de marca (decisión del propietario, 2026-12-16; ADR-009).
  - Mientras se busca el enlace, si se pulsa, el icono se atenúa y el álbum se abre en cuanto se encuentra.
- Al pulsarlo:
  1. Si se conoce el **álbum** en Spotify, se abre el álbum.
  2. Si no, se abre una **búsqueda en Spotify** con el artista y el título (decisión del propietario, 2026-12-16).
- Cómo se busca el álbum en MusicBrainz, en este orden, quedándose con el primero que sirva:
  1. Si la edición viene de MusicBrainz, su propio álbum (release group).
  2. Si viene de Discogs, el álbum o la edición de MusicBrainz enlazados a su página de Discogs (master o edición).
  3. Por código de barras de la edición.
  4. Por artista y título, solo con **coincidencia fiable**.
  - Del álbum encontrado vale el enlace de Spotify de cualquiera de sus ediciones (MusicBrainz suele guardarlo en la edición digital, no en la de vinilo).
- Coincidencia fiable = artista y título normalizados coinciden (sin acentos, mayúsculas ni sufijos tipo "(Remastered)", "Deluxe Edition").
- Si la edición está en una lista, el resultado se guarda con ella para no repetir la búsqueda; si no se encontró, se vuelve a buscar cuando la última comprobación tenga más de 30 días.
- Sin conexión, o si MusicBrainz no responde, el botón abre la búsqueda en Spotify, sin mensaje de error, y no se guarda nada (se volverá a intentar la próxima vez).
- Se abre la app de Spotify si está instalada; si no, el navegador.

```gherkin
Escenario: Álbum encontrado
  Dado una edición cuyo álbum tiene enlace de Spotify en MusicBrainz
  Cuando pulso el icono de Spotify en su ficha
  Entonces se abre ese álbum en Spotify

Escenario: Álbum no encontrado
  Dado una edición cuyo álbum no tiene enlace de Spotify en MusicBrainz
  Cuando pulso el icono de Spotify
  Entonces se abre la búsqueda de Spotify con el artista y el título

Escenario: Coincidencia no fiable
  Dado una edición sin código de barras que MusicBrainz no reconoce
  Y la búsqueda por artista y título devuelve otro título
  Cuando pulso el icono de Spotify
  Entonces se abre la búsqueda de Spotify, no ese otro álbum

Escenario: Resultado guardado
  Dado una edición de mi Biblioteca cuyo enlace ya se buscó
  Cuando vuelvo a abrir su ficha
  Entonces no se consulta MusicBrainz otra vez

Escenario: Reintento pasados 30 días
  Dado una edición de mi Biblioteca cuyo álbum no se encontró hace más de 30 días
  Cuando abro su ficha
  Entonces se vuelve a buscar en MusicBrainz

Escenario: Sin conexión
  Dado que no hay conexión
  Cuando pulso el icono de Spotify
  Entonces se abre la búsqueda de Spotify sin mensaje de error
  Y no se guarda el resultado
```

### RF-12 · Copia de seguridad — ⏸️ APLAZADO (fuera de v1)
> Decisión del propietario (P-06): por ahora no se implementa ningún mecanismo de copia de seguridad. Riesgo aceptado: si se pierde o se cambia el móvil, o se desinstala la app, la colección se pierde. Se conserva la definición para retomarla. No implementar.

Definición (cuando se retome):
- Exportar Biblioteca y Wishlist a un archivo (datos + opcionalmente imágenes) con el selector de archivos de Android.
- Importar desde ese archivo (fusionando o reemplazando, a elección).

### RF-13 · Ajustes
Cuarta pestaña de la barra inferior, **Ajustes**:

- **Ordenación por defecto** (Artista, Año ↑, Año ↓ o Título) y **vista por defecto** (Estantería o Lista) de la Biblioteca y la Wishlist. Se guardan en el móvil. Cambiar el orden o la vista desde una lista vale para esa lista mientras la app sigue abierta y no cambia el valor por defecto.
- **Token de Discogs** (RF-14): dice si hay uno guardado, sin mostrarlo, y permite cambiarlo con la misma comprobación que en la bienvenida.
- **Acerca de:** versión de la app; fuentes de datos (Discogs, y como respaldo MusicBrainz y Cover Art Archive) con la atribución «Data provided by Discogs» enlazada a discogs.com y el aviso de no afiliación a Discogs (ADR-005); fuente tipográfica DM Sans (SIL Open Font License).

```gherkin
Escenario: Orden por defecto
  Dado que en Ajustes elijo "Título" como orden por defecto
  Cuando vuelvo a abrir la app y entro en mi Biblioteca
  Entonces está ordenada por título

Escenario: Vista por defecto
  Dado que en Ajustes elijo la vista "Lista"
  Cuando entro en mi Wishlist
  Entonces la veo en lista

Escenario: Cambiar el token
  Dado que estoy en Ajustes
  Cuando pulso "Cambiar token" y pego uno que Discogs acepta
  Entonces se guarda el token nuevo y vuelvo a Ajustes

Escenario: Acerca de
  Dado que estoy en Ajustes
  Entonces veo la versión de la app, las fuentes de datos y sus atribuciones
```

### RF-14 · Token de Discogs de cada usuario
Cada persona que usa la app pone su propio token personal de Discogs (ADR-006).

- En el primer uso, una pantalla de bienvenida explica para qué sirve el token y cómo obtenerlo, paso a paso:
  1. Entrar en discogs.com con tu cuenta (o crear una gratis).
  2. Ir a Ajustes → Desarrolladores (enlace directo desde la app).
  3. Pulsar «Generate new token» y copiarlo.
  4. Pegarlo en la app.
- El token es **obligatorio**: no se entra en la app hasta que Discogs confirma que es válido.
- Se guarda cifrado solo en ese móvil y solo se envía a Discogs.
- Si Discogs lo rechaza más tarde, la colección sigue disponible y Buscar avisa y permite poner uno nuevo.

```gherkin
Escenario: Primer uso con un token válido
  Dado que abro la app por primera vez
  Cuando pego mi token de Discogs y pulso "Empezar"
  Y Discogs lo acepta
  Entonces se guarda y entro en mi Biblioteca
  Y la próxima vez que abra la app no se me vuelve a pedir

Escenario: Token incorrecto
  Dado que estoy en la bienvenida
  Cuando pego un token que Discogs rechaza
  Entonces se me indica que el token no es válido
  Y sigo en la bienvenida

Escenario: Sin conexión en el primer uso
  Dado que estoy en la bienvenida sin conexión
  Cuando pulso "Empezar"
  Entonces se me indica que hace falta conexión para comprobar el token
  Y no se guarda

Escenario: Discogs rechaza el token guardado
  Dado que Discogs ya no acepta mi token
  Cuando busco un disco
  Entonces Buscar me avisa y me deja poner un token nuevo
  Y mi Biblioteca y mi Wishlist siguen disponibles
```

### RF-15 · Exportar la Wishlist a PDF
Para llevar la lista a una tienda o tenerla a mano fuera de la app.

- Botón **«Exportar PDF»** en la cabecera de la Wishlist; solo aparece si tiene algún disco.
- Salen **todos** los discos de la Wishlist, en el orden elegido en ese momento (Artista, Año o Título), aunque haya texto en el filtro.
- Cada disco: la carátula y, a su lado, sus datos: «Título – Artista», el año y «EAN: código».
  - Sin carátula guardada se dibuja la etiqueta genérica con artista y título, como en el visor (RF-10).
  - Sin año o sin código, esa línea no aparece. Con varios códigos sale el primero válido; un UPC-A de 12 cifras se escribe como EAN-13 con un 0 delante.
- Disposición, a elegir al exportar:
  - **Lista:** todas las carátulas a la izquierda.
  - **Alterna:** la primera a la izquierda, la siguiente a la derecha, y así sucesivamente.
- Página A4. Arriba: «Mi wishlist», la fecha y el número de discos. Abajo: número de página y «Data provided by Discogs» (ADR-005).
- Al terminar se elige:
  - **Guardar:** en la carpeta Descargas del móvil, como `wishlist-AAAA-MM-DD.pdf` (si ya existe, Android le añade un número).
  - **Compartir:** abre el menú de Android para mandarlo a cualquier app que admita PDF.
- La primera vez que se comparte, la app avisa de que las carátulas de Discogs son solo para uso personal (ADR-008); tras aceptarlo no vuelve a avisar.
- Más adelante se podrá elegir un fondo para el PDF (ver ideas en 04).

```gherkin
Escenario: Exportar en lista
  Dado que mi Wishlist tiene 3 discos ordenados por título
  Cuando exporto el PDF en modo "Lista"
  Entonces el PDF tiene los 3 discos en ese orden
  Y todas las carátulas están a la izquierda con sus datos a la derecha

Escenario: Exportar alterna
  Dado que mi Wishlist tiene 3 discos
  Cuando exporto el PDF en modo "Alterna"
  Entonces la carátula del 1.º y del 3.º están a la izquierda y la del 2.º a la derecha

Escenario: Disco sin carátula ni código
  Dado un disco de la Wishlist sin carátula guardada ni código de barras
  Cuando exporto el PDF
  Entonces sale con la etiqueta genérica y sin la línea "EAN"

Escenario: Guardar en el móvil
  Cuando exporto el PDF y pulso "Guardar"
  Entonces se guarda en Descargas y se me indica su nombre

Escenario: Compartir
  Cuando exporto el PDF y pulso "Compartir"
  Entonces la primera vez se me avisa del uso personal de las carátulas
  Y después se abre el menú de Android para elegir la app

Escenario: Wishlist vacía
  Dado que mi Wishlist no tiene discos
  Entonces no aparece "Exportar PDF"
```

## 4. Requisitos no funcionales

| ID | Requisito |
|----|-----------|
| RNF-01 | La colección se consulta y ordena sin conexión. Búsqueda y escaneo de discos nuevos requieren conexión. |
| RNF-02 | Listados fluidos con el tamaño de colección previsto: 100–200 discos (se prueba con 500 de margen). |
| RNF-03 | Ficha de un disco guardado abre en < 500 ms. Búsqueda online responde en < 3 s en condiciones normales. |
| RNF-04 | Visor 3D a ≥ 30 fps en gama media; nunca bloquea la ficha. |
| RNF-05 | Respetar límites de las APIs (cola de peticiones con reintentos y espera ante errores 429). |
| RNF-06 | Accesibilidad: soporte de TalkBack, tamaños de texto del sistema, contraste AA. |
| RNF-07 | Tema claro/oscuro según el sistema, ambos con la identidad visual de §5 (paleta fija, sin colores dinámicos del sistema). |
| RNF-08 | Idioma de la interfaz: **solo español** (P-11). Textos en `strings.xml` por práctica estándar de Android, sin traducciones. |
| RNF-09 | Sin telemetría ni analítica propias (P-05). Única excepción: las métricas de uso de ML Kit en el escáner (ADR-004). |
| RNF-10 | Imágenes de portada guardadas localmente al añadir un disco (visibles sin conexión). |
| RNF-11 | Las actualizaciones de la app se instalan encima de la anterior sin perder datos (misma clave de firma, migraciones de base de datos sin pérdida). |
| RNF-12 | Compatibilidad: Android 12 (API 31) en adelante; se compila contra el último SDK estable. |

## 5. Identidad visual (P-10)

**Estilo:** escandinavo pop / optimista. Base cálida, natural y despejada (madera clara, blanco roto, verde de planta, mucho aire) con acentos pop de color, como las propias portadas. La colección se siente como una pared de baldas en un salón luminoso.

**Referencia:** `specs/design/referencia-biblioteca.png` (inspiración de ambiente, no se reproduce literalmente).

Principios:
- **Las portadas son las protagonistas.** La interfaz es neutra y cálida para que el color lo pongan los discos.
- **Estantería como metáfora central** de la vista de colección (RF-07): baldas de madera clara con sombra suave, portadas de frente y el vinilo asomando en su color real (negro, transparente, dorado, azul…), como en la referencia.
- **Formas suaves:** esquinas redondeadas generosas, botones tipo píldora, sombras cálidas y difusas (sin sombras grises duras).
- **Optimismo:** microanimaciones con rebote ligero (añadir a la biblioteca, mover desde la wishlist), estados vacíos ilustrados y con tono amable ("Tu estantería está esperando su primer disco").
- **Detalles orgánicos** puntuales (hojas, plantas) en estados vacíos o cabeceras, nunca recargando la interfaz.

Paleta de partida (ajustable):

| Rol | Claro | Oscuro |
|-----|-------|--------|
| Fondo (pared) | Blanco roto cálido `#F4EEE6` | Nogal oscuro `#2A2420` |
| Superficie (balda / tarjeta) | Roble claro `#DDBF94` | Nogal `#4A3B2F` |
| Texto | Tinta cálida `#1F1C19` | Crema `#F4EEE6` |
| Secundario (planta) | Verde salvia `#5F7F50` | Verde salvia claro `#8FAF7E` |
| Acentos pop | Coral `#EF5A3C` · Amarillo sol `#F6C945` · Azul cielo `#6FA8DC` · Rosa chicle `#F49AC1` | mismos acentos |

- Tipografía: sans geométrica y redondeada con pesos gruesos para títulos (propuesta: DM Sans, incluida en la app).
- **Sin colores dinámicos del sistema** (Material You): la paleta es fija para mantener la identidad.
- **Logo:** diseño propio (`specs/design/logo.png`): vinilo negro con brillo y etiqueta amarilla, con «BiblioVinilos» y «RUIZ-2026» en curva, sobre fondo naranja `#FF914D`. El icono adaptativo, el splash y el logo de la bienvenida se generan a partir de él. A tamaño de icono el texto de la etiqueta no se lee; en el splash, sí.

## 6. Fuera de alcance en v1

- Usuarios, cuentas, login (C-01, permanente).
- iOS (C-02, permanente).
- Integración con la cuenta de Discogs del usuario: no se importa, exporta ni sincroniza colección ni wantlist (exportar la Wishlist a un PDF propio, RF-15, no toca Discogs). Discogs solo se usa como catálogo para obtener los datos de cada edición (P-12).
- Copias múltiples de una edición y Wishlist a nivel de obra (R-01, R-02).
- Ordenación o agrupación por género o estilo (P-05).
- Copia de seguridad (RF-12, aplazado por decisión del propietario).
- Otros idiomas distintos del español (P-11).
- Sincronización entre dispositivos y nube propia.
- Publicación en stores (C-03, permanente).
- Precios/valoración de mercado, compraventa.
- Reproducción de audio dentro de la app.
- Estado de conservación, ubicación física, préstamos (candidatos a futuras versiones, ver P-03).
