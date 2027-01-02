# Ajustes de Folvira

Diseño común de la familia, implementado con los componentes Material 3 existentes de Folvira, sin copiar código ni dependencias de otros proyectos.

- Cabecera compacta con icono instalado real, nombre, propósito, versión/build y tipo de compilación o canal de la versión.
- Apariencia, archivos, actualizaciones GitHub, diagnóstico/privacidad y Acerca de. Las opciones de archivos, tema y lenguaje siguen utilizando su estado y rutas originales; no se solicitan permisos adicionales.
- En Acerca de se distingue el mantenimiento independiente de Nicolás Rivas (@KoalaSan) de la autoría original Findex/aiyu-ayaan. Se conservan las atribuciones, licencia Apache-2.0 y enlaces a componentes.
- Sin funciones de analítica inventadas: Track.send es un no-op y la política del proyecto excluye informes remotos automáticos. Los informes requieren una vista previa voluntaria. El actualizador y el capturador mantienen sus mecanismos previos; las mejoras de comportamiento son una intervención separada.
- La validación Android abre Ajustes desde Inicio, cambia/recupera un ajuste persistente, navega a Actualizaciones, informe y Acerca de, consulta los créditos originales y cambia el idioma a español. La ejecución en emuladores valida con escalado 100% y 130% y guarda capturas de la UI real sin enviar informes ni instalar actualizaciones.
