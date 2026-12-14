# ADR-004 · ML Kit en el escáner pese a sus métricas de uso

- **Estado:** aceptado
- **Fecha:** 2026-12-14
- **Requisitos:** RF-01, RNF-09, T-30
- **Afecta a:** constitución P-05 (revisión 3)

## Contexto
El plan técnico eligió CameraX + ML Kit Barcode Scanning con el modelo empaquetado. Al empezar T-30 se comprobó en la documentación de Google (términos de ML Kit y «Android data disclosure», revisadas el 2026-12-14) que, aunque la lectura se hace en el propio dispositivo y ni las imágenes ni los códigos salen de él, ML Kit **envía a Google métricas de uso y diagnóstico** por HTTPS:

- Información del dispositivo (fabricante, modelo, versión del sistema, aceleradores disponibles).
- Nombre del paquete y versión de la app, identificador por instalación.
- Rendimiento (latencia), configuración de la API, tamaños de entrada y salida, tipo de evento y códigos de error.
- Solo con autozoom: identificador de sesión, cambios de zoom y recuadros previstos.

No existe forma documentada de desactivarlo. Esto chocaba con P-05 («sin telemetría; solo se contacta con las APIs de catálogo»).

Alternativa evaluada: zxing-cpp (Apache 2.0, sin red), con la misma integración en CameraX.

## Decisión
El propietario decide **mantener ML Kit** y modificar P-05 para admitir esta excepción concreta. Medidas para limitarla:

- Modelo empaquetado (`com.google.mlkit:barcode-scanning`), sin descargas de Google Play Services.
- Solo los formatos EAN-13, UPC-A y EAN-8.
- **Autozoom desactivado**, para no enviar los datos adicionales de sesión y zoom.
- ML Kit solo se ejecuta con el escáner abierto.

## Consecuencias
- RNF-09 y P-05 recogen la excepción; ninguna otra biblioteca puede enviar telemetría.
- Los términos de ML Kit obligan a informar a los usuarios: la app es de uso exclusivamente personal (constitución) y el propietario queda informado con este ADR.
- Si en el futuro se quiere privacidad total, el escáner está aislado tras una interfaz (`BarcodeAnalyzer`) y puede cambiarse por zxing-cpp sin tocar el resto.
