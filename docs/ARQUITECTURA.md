# Arquitectura

Folvira es una aplicación Android nativa en Kotlin con Jetpack Compose y Material 3 Expressive. Los módulos de origen se conservan; el namespace interno permanece por compatibilidad de compilación y la identidad instalada es independiente.

| Módulo | Responsabilidad |
| --- | --- |
| :app | Activity de inicio, inyección Hilt, permisos, integración Android, identidad y firma |
| :core | Acceso a almacenamiento, bases Room, DataStore, operaciones, servicios en primer plano, red, archivo cifrado y actualización |
| :ui | Pantallas Compose, navegación, preferencias, visores, tema y diálogo de actualización |
| :baselineprofile | Generación de perfiles de inicio y rendimiento, no funcionalidad del usuario |

## Flujos relevantes

- **Operaciones de archivos:** pantallas → coordinador de operaciones → servicio de trabajo en primer plano → almacenamiento y notificación de progreso; no se ejecuta una eliminación sin la acción correspondiente del usuario.
- **Configuración y datos:** DataStore para opciones, Room para datos de aplicación. Claves de cifrado se gestionan localmente con Android Keystore y contraseña donde corresponda.
- **Identidad:** `es.koalasan.folvira` (producción), `es.koalasan.folvira.debug` (pruebas), independientes del paquete original. `.FolviraVault` y `.FolviraTrash` están separados; los analizadores omiten las carpetas protegidas de las dos ediciones.
- **Actualización:** `core/update` consulta GitHub Releases por canal y exige nombre/digest de APK adecuados; las descargas HTTPS se verifican para confirmar integridad, paquete, versión y certificado antes de mostrar el instalador de Android.
- **Informes:** `SuiteReports` mantiene un resumen técnico limitado localmente, sin mensajes de excepción. Ajustes ofrece vista previa y, únicamente por elección del usuario, abre un formulario de GitHub Issues. No envía informes por sí mismo.

Se mantienen notas históricas útiles de implementación upstream en `development/docs/`, identificadas explícitamente como referencia de origen y no como instrucciones actuales de Folvira.
