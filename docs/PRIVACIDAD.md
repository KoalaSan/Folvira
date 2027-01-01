# Privacidad y permisos

Folvira trabaja principalmente con datos del dispositivo. No incluye los SDK activos de estadísticas de uso o informes remotos anteriores al fork, ni necesita una cuenta propia. Las conexiones de red se usan para operaciones de archivos que el usuario configura y para consultar o descargar actualizaciones desde GitHub.

| Acceso | Finalidad |
| --- | --- |
| Almacenamiento y acceso a todos los archivos (según Android) | Navegar, copiar, mover, comprimir y administrar archivos seleccionados |
| Visibilidad de paquetes / acceso de uso concedido en Ajustes | Analizar tamaños y posibles restos de aplicaciones instaladas; no se envía inventario a servidores |
| Red | Acceso a servidores configurados, compartir localmente, sincronización y comprobación de nuevas versiones |
| Notificaciones y servicios de primer plano | Mostrar progreso y avisos de operaciones, reproducción o actualizaciones |
| Biometría | Desbloqueo opcional de la bóveda |
| Instalar paquetes | Ofrecer una descarga verificada al instalador del sistema, con autorización de Android y del usuario |

## Diagnóstico voluntario

El informe se compone localmente. El resumen opcional incluye tipos de fallo y nombres técnicos de frames de código, no mensajes completos de excepción, Logcat, contactos, portapapeles, contenido ni nombres de archivos. Puedes borrar el diagnóstico local. El usuario escribe una descripción, revisa el contenido y decide si abrir GitHub. Si el repositorio es público, el informe también podrá ser público: no introduzcas datos privados.

## Archivos y conexiones

La bóveda y papelera pertenecen a Folvira; no se promete migración automática desde Findex. La aplicación conserva compatibilidad con protocolos de red locales que pueden no estar cifrados. Usa protocolos cifrados (SFTP, FTPS y WebDAVS) cuando el servidor lo permita, y comparte archivos únicamente con dispositivos y redes de confianza. Las operaciones de actualización se limitan a HTTPS de GitHub.
