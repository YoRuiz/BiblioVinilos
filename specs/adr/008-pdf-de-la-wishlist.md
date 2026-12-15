# ADR-008 · PDF de la Wishlist con el generador de Android

- **Estado:** aceptado
- **Fecha:** 2026-12-15
- **Requisitos:** RF-15, RNF-10
- **Relacionado con:** ADR-005 (imágenes de Discogs)

## Contexto
El propietario quiere exportar su Wishlist a un PDF con las carátulas para guardarlo o mandarlo a otras apps.
Las imágenes de Discogs tienen licencia personal y no transferible (ADR-005): guardarlas o mandárselas uno mismo encaja; pasarlas a otras personas, en rigor, no.

## Decisión
- El PDF se genera con `android.graphics.pdf.PdfDocument`, que trae Android: sin dependencias nuevas, todo en el móvil y sin conexión (se usan las portadas guardadas, RNF-10).
- Se guarda en Descargas con `MediaStore` (sin permisos) o se comparte con un `FileProvider` y el menú de Android.
- El PDF lleva «Data provided by Discogs» en el pie.
- La primera vez que se comparte, la app avisa de que las carátulas de Discogs son solo de uso personal. El propietario acepta este aviso (2026-12-15) frente a quitar las carátulas al compartir.

## Consecuencias
- La responsabilidad de no repartir las carátulas a terceros queda en quien usa la app, avisado.
- Fondos o estilos del PDF se añadirían sobre este mismo generador.
