# Firma persistente, actualizaciones y publicación

Una instalación de producción debe conservar **el mismo certificado de firma de Folvira** durante todas las actualizaciones. No uses la clave de Findex, otra aplicación o una clave generada por cada ejecución. El paquete de producción es `es.koalasan.folvira`. La compilación de pruebas utiliza otro paquete y firma de depuración.

## Configuración una vez por aplicación

El propietario conserva de forma segura una copia cifrada de la clave de firma de Folvira. No se guarda en Git, mensajes, artefactos de CI ni código. Para utilizar GitHub Actions, configura los siguientes **secrets del repositorio** mediante el canal seguro de GitHub:

| Secret | Contenido |
| --- | --- |
| KEYSTORE_BASE64 | Archivo de firma persistente de Folvira, codificado base64 |
| KEYSTORE_PASSWORD | Contraseña de ese archivo |
| KEY_ALIAS | Alias de la clave de Folvira |
| KEY_PASSWORD | Contraseña de la clave |

Configura también la **variable de repositorio** `FOLVIRA_SIGNER_SHA256`: huella SHA-256 pública del certificado de producción esperado, exactamente 64 caracteres hexadecimales sin separadores. El workflow falla si falta configuración o el APK no coincide con esa huella. La huella no es una clave privada.

Los secrets no se imprimen ni se incluyen en el APK. El proceso de compilación reconstruye la clave en un archivo temporal con permisos restringidos, lo borra al salir y no usa una clave de depuración como sustituto. No cambies la huella o la clave para resolver un fallo de firma; recupera la identidad original antes de publicar.

## Proceso

1. Cambia `version.properties` a una versión nueva y código superior al de cualquier release anterior. Registra el cambio en `CHANGELOG.md`.
2. Comprueba los tests y la instalación de prueba.
3. En Actions, ejecuta **Folvira signed release** sobre `master`. Por defecto, `publish = false` solo prepara un artefacto firmado; no publica.
4. Verifica ese artefacto. Para publicar, ejecuta explícitamente con `publish = true`. El trabajo valida nuevamente SHA-256, paquete, código, certificado, versión y continuidad con las releases anteriores. No sobrescribe una release existente ni publica una versión con código inferior o igual.
5. Comprueba [Releases](https://github.com/KoalaSan/Folvira/releases) y prueba la actualización desde una instalación anterior compatible.

## Protocolo en GitHub

La release debe tener etiqueta `v<versionName>` y estos tres recursos:

- `Folvira-<versionName>.apk` — APK de producción firmado, no debug.
- `update.json` — campos `packageName`, `versionName`, `versionCode`, `apkName`, `sha256`.
- `SHA256SUMS.txt` — digest SHA-256 del APK.

El actualizador de Folvira permite elegir canal estable, beta o alpha, comprobar manualmente y activar/desactivar la comprobación automática. Solo usa el repositorio `KoalaSan/Folvira` por HTTPS. Requiere el digest del recurso de GitHub y comprueba el SHA-256, firma, identidad y versión antes de instalar. Si hay un manifiesto de actualización, también lo verifica. Android solicita confirmación al usuario.

## Compilación local de producción

`build-release.sh` exige las variables locales `ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` y `FOLVIRA_SIGNER_SHA256`; no las incluye en el repositorio. Genera y verifica los archivos de `dist/`, sin publicar nada.

**Nunca** publiques una compilación debug, una APK sin firma o una APK firmada con una clave nueva que no pueda actualizar las instalaciones anteriores.

**Entornos de firma y publicación:** configurar los secretos de la clave únicamente en el entorno `folvira-signing`, limitado a `master`. Mantener `FOLVIRA_SIGNER_SHA256` como variable no secreta del repositorio para ambas fases. El trabajo de publicación se ejecuta en `folvira-production`, igualmente limitado a `master`.


## Validación de producción sin firma

La acción [Validate Folvira production variant](https://github.com/KoalaSan/Folvira/actions/workflows/production-validation.yml) compila la **misma variante release** con optimización R8, reducción de recursos, identificador de producción y configuración de arquitectura. Para comprobarla antes de configurar la clave de firma, utiliza el modo explícito de validación sin firma:

```bash
./gradlew --no-daemon -PfolviraUnsignedProductionValidation=true :app:assembleRelease
```

El resultado **no se firma, no es instalable ni se publica**, y CI conserva únicamente los informes de validación, no el APK. El proceso de publicación firmado desactiva expresamente esa opción y exige las credenciales y la identidad de firma persistente.
