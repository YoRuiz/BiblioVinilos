# ADR-005 · Portadas guardadas en el dispositivo y atribución a Discogs

- **Estado:** aceptado
- **Fecha:** 2026-12-14
- **Requisitos:** RF-04, RF-05, RF-06, RNF-10, T-41
- **Afecta a:** especificación RF-04, plan técnico §3.1

## Contexto
El plan técnico dejaba pendiente revisar los Términos de uso de la API de Discogs respecto al almacenamiento local. Revisados el 2026-12-14 (versión del 27 de mayo de 2025, support.discogs.com, «API Terms of Use»):

- **Datos de texto** (títulos, notas, fechas, formato, canciones, códigos de barras e identificadores, créditos, versiones): licencia **CC0**, sin derechos reservados.
- **Imágenes**: «Restricted Data». Licencia limitada, personal, no transferible y revocable para crear y ejecutar aplicaciones; prohibido transferirlas a terceros y usarlas con fines comerciales.
- Cláusula general: no mostrar contenido con más de seis horas de antigüedad respecto a Discogs y no guardarlo más tiempo del necesario para dar el servicio a los usuarios de la aplicación.
- **Atribución obligatoria**: junto a los datos de Discogs, el aviso «Data provided by Discogs» enlazado a la página de discogs.com con esos datos (sin `nofollow`); y en la aplicación o en su documentación de uso, el aviso de no afiliación.

RNF-10 pide guardar las portadas en el dispositivo al añadir un disco para verlas sin conexión, lo que roza la cláusula de almacenamiento.

## Decisión
El propietario decide **mantener RNF-10** (opción A):

- Las portadas se descargan y guardan en el almacenamiento privado de la app solo al añadir una edición a la Biblioteca o la Wishlist, y se borran cuando la edición deja de estar en las listas (limpieza de huérfanas).
- Interpretación: en una app de uso exclusivamente personal, nunca distribuida (C-03) y sin fines comerciales, consultar la propia colección sin conexión es el servicio que justifica conservarlas. Las imágenes no se transfieren a nadie: no hay backend ni copia de seguridad (RF-12 aplazado).
- Los datos de texto (CC0) se guardan en la instantánea sin restricciones (P-04).
- **Atribución**: la ficha de una edición de Discogs muestra «Data provided by Discogs» enlazado a su página. Se usa el texto exacto que exigen los términos, en inglés, por ser un aviso legal. El aviso de no afiliación va en el README y, cuando exista, en una pantalla «Acerca de».

## Consecuencias
- RF-04 incluye el aviso de atribución; el plan §3.1 recoge estas reglas en lugar de la revisión pendiente.
- Si Discogs cambia los términos o revoca el acceso, las portadas guardadas siguen en el dispositivo; se revisará entonces.
- Esto es una interpretación del propietario, no un asesoramiento legal.
