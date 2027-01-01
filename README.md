<div align="center">
  <h1>Folvira</h1>
  <p>Explorador y administrador de archivos para Android, con Material 3 Expressive.</p>
  <a href="https://github.com/KoalaSan/Folvira/actions/workflows/suite-ci.yml"><img alt="Validación Android" src="https://github.com/KoalaSan/Folvira/actions/workflows/suite-ci.yml/badge.svg"></a>
  <a href="LICENSE"><img alt="Licencia Apache 2.0" src="https://img.shields.io/badge/license-Apache--2.0-blue"></a>
  <a href="https://github.com/KoalaSan/Folvira/releases"><img alt="Descargas y versiones" src="https://img.shields.io/badge/GitHub-Releases-2E7D5B"></a>
</div>

## Qué es Folvira

Un gestor de archivos independiente para Android. Su interfaz combina verde bosque y violeta, con tema claro, oscuro, AMOLED y colores dinámicos Material You opcionales.

### Funciones principales

- Exploración de almacenamiento interno, tarjetas SD y unidades USB compatibles; pestañas, favoritos, búsqueda, historial, operaciones de archivos y selección múltiple.
- Análisis de almacenamiento, archivos grandes, duplicados y herramientas de limpieza.
- Gestión de ZIP, 7z, TAR y lectura de RAR, junto con visores integrados de distintos tipos de archivo.
- Conexiones de red SMB, FTP/S, SFTP y WebDAV/S; sincronización de carpetas y transferencia local según la configuración del usuario.
- Papelera y bóveda cifrada independientes de otras aplicaciones.
- Actualizaciones desde este repositorio, con verificación de integridad, versión, identidad del paquete y firma.
- Informes de problemas voluntarios desde Ajustes, con vista previa y diagnóstico técnico opcional.

## Estado y descargas

El proyecto parte de la versión **0.1.0**, build **1**. La compilación de prueba se completó el 1 de enero de 2027 ([ejecución de CI](https://github.com/KoalaSan/Folvira/actions/runs/53130085088)). La comprobación de instalación en un teléfono físico y la primera publicación con firma de producción quedan pendientes.

| Canal | Identificador | Distribución |
| --- | --- | --- |
| Pruebas | `es.koalasan.folvira.debug` | [Artefactos de CI](https://github.com/KoalaSan/Folvira/actions/workflows/suite-ci.yml); firma de depuración, solo para pruebas |
| Producción | `es.koalasan.folvira` | [Releases](https://github.com/KoalaSan/Folvira/releases), tras validación y firma persistente |

La versión de pruebas no sustituye ni actualiza la de producción. No desinstales Findex ni borres sus datos para probar Folvira.

## Compilación

Requisitos: JDK 21, Android SDK Platform 37.0, Build Tools 37.0.0, acceso a dependencias Gradle. Se conserva el wrapper fijado en el repositorio.

```bash
./gradlew :core:testDebugUnitTest :ui:testDebugUnitTest :app:assembleDebug
```

APK de prueba: `app/build/outputs/apk/debug/app-debug.apk`.
Para instalar y abrir la versión de prueba en un dispositivo de desarrollo conectado: `./run.sh`.

La aplicación requiere Android 8 (API 26) o posterior. El acceso a todos los archivos y demás permisos se solicita de acuerdo con las funciones habilitadas; consulta [Privacidad](docs/PRIVACIDAD.md).

## Documentación

- [Arquitectura y módulos](docs/ARQUITECTURA.md)
- [Privacidad y permisos](docs/PRIVACIDAD.md)
- [Firma, publicación y actualizaciones](docs/PUBLICACION.md)
- [Plan de pruebas y contribución](CONTRIBUTING.md)
- [Historial de versiones de Folvira](CHANGELOG.md)
- [Origen del código y atribuciones](docs/UPSTREAM.md)

Para reportar un problema, usa **Ajustes → Reportar un problema** o abre una [incidencia](https://github.com/KoalaSan/Folvira/issues/new/choose). No adjuntes información privada.

## Licencia y créditos

Folvira deriva de [Findex de aiyu-ayaan](https://github.com/aiyu-ayaan/Findex), revisión original [23262a5](https://github.com/aiyu-ayaan/Findex/commit/23262a58d3961309d5eed8fad11f16dc38ace00d). Mantiene su historial, autoría y licencia [Apache-2.0](LICENSE). La adaptación independiente y su mantenimiento corresponden a KoalaSan. Consulta [las atribuciones](docs/UPSTREAM.md) y la pantalla de agradecimientos de la app.
