# Reglas de R8 específicas de BiblioVinilo (se ampliarán con Retrofit/serialización en T-20).

# T-80: ML Kit (escáner, RF-01) crea sus componentes por reflexión con el constructor vacío de cada
# ComponentRegistrar; R8 los quitaba y en la versión release salía NoSuchMethodException al arrancar.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
