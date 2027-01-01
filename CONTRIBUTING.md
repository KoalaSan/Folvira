# Contribuir y comprobar Folvira

## Desarrollo

1. Crea una rama desde el estado actual de `master`. Conserva atribución y licencia.
2. Mantén identificadores del producto y esquemas de almacenamiento; documenta migraciones, si existen.
3. Sigue Material 3 Expressive con roles semánticos, modo claro/oscuro y accesibilidad. No introduzcas servicios de telemetría ni permisos no justificados.
4. Si cambias operaciones de archivos, prueba casos normales y errores sin borrar archivos del usuario.
5. Ejecuta las pruebas y compila:

   ```bash
   ./gradlew :core:testDebugUnitTest :ui:testDebugUnitTest :app:assembleDebug
   ```

6. Revisa el APK de prueba y su firma. Nunca publiques un APK de depuración como actualización de producción.

## Comprobaciones en el teléfono

- Inicio limpio, permisos según uso y navegación.
- Copia, movimiento, compresión y papelera con datos de prueba, sin tocar datos personales.
- Búsqueda, pestañas, tarjetas SD/USB y visores.
- Cambio de tema, idioma, modo claro/oscuro y AMOLED.
- Informe de problemas sin envío automático y botón de borrado de diagnósticos.
- Actualización: descarga verificada, rechazo de versión inferior/firma errónea y confirmación de Android.

El CI genera artefactos de depuración y ejecuta los tests unitarios del proyecto; no sustituye las comprobaciones físicas. Ante una incidencia, usa la plantilla de GitHub y evita datos privados.
