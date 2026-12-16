# Registro de cambios

Este archivo resume los cambios relevantes de las fases 1 a 3. Se organiza por etapa y sigue el historial incremental del repositorio; no se asignan fechas porque los cambios se documentaron por commit, sin una versión publicada.

## Fase 1 — Diagnóstico

- Se revisaron la configuración de Ant y NetBeans, `web.xml`, las dependencias empaquetadas, los paquetes Java, los beans CDI/JSF y las vistas Facelets.
- Se identificó la configuración heredada de Java 6, Tomcat y Java EE, junto con las bibliotecas JSF/JSTL basadas en `javax.*` y un controlador JDBC antiguo.
- Se documentaron los namespaces XHTML obsoletos, las expresiones EL mezcladas y el uso de JSTL para condiciones dependientes del estado de sesión.
- Se señaló que la baja de artículos ya era lógica (`bajaLogica = 1`) y que las operaciones de edición necesitaban autorización del lado del servidor.
- Se elaboró el diagnóstico en [`diagnostico.md`](diagnostico.md).

## Fase 2 — Migración a Java 17 y Jakarta

### Compilación y plataforma

- Se actualizó el proyecto Ant/NetBeans para compilar con Java 17 mediante `--release 17` y se renovaron las referencias de APIs y librerías del servidor.
- Se migró `web.xml` a los namespaces y APIs Jakarta y se configuró el despliegue de la aplicación como WAR.
- La configuración inicial para Jakarta EE 11/Servlet 6.1 se ajustó posteriormente para coincidir con GlassFish 7.1.1 y Jakarta EE 10/Servlet 6.0, la plataforma realmente utilizada.
- Se actualizó el controlador PostgreSQL y se corrigió el classpath Jakarta para GlassFish. También se eliminaron del artefacto de despliegue las dependencias históricas incompatibles que causaban errores al cargar etiquetas JSP/JSF.

### Código Java y seguridad

- Se migraron los validadores de Jakarta Faces conservando la lógica y los mensajes de validación.
- Se hicieron serializables los modelos usados por beans de sesión y se sustituyó `finalize()` en `AccesoDatos` por un cierre explícito de recursos, manteniendo las consultas y reglas existentes.
- Se migró `FiltroAcceso` a Jakarta Servlet y se alineó su identidad de sesión con el bean CDI.
- Se sustituyeron los Managed Beans por beans CDI con nombres EL y ámbitos apropiados. `LoginJB` utiliza `Identificado` como fuente de estado de autenticación.
- Se agregó autorización administrativa en el servidor para alta, modificación y baja lógica de artículos. La baja continúa guardando `bajaLogica = 1`.

### Vistas y recursos

- Se actualizaron los namespaces de las plantillas y páginas XHTML a Jakarta Faces y Jakarta Tags, y se unificaron las expresiones EL con `#{...}`.
- Las condiciones dinámicas de sesión y rol se migraron de JSTL a atributos `rendered` o fragmentos JSF, conservando los nombres EL y los flujos existentes.
- Se revisaron las páginas de catálogo duplicadas y se conservaron; se corrigieron rutas de imágenes que impedían cargar recursos en el navegador.

### Verificación de la migración

- Se prepararon la compilación y el despliegue del WAR en GlassFish 7.1.1.
- Se añadieron pruebas para validadores, autenticación, estado de sesión y autorización de operaciones de artículos. La suite se ejecuta desde Ant con `clean test`.
- Se verificó el despliegue limpio en GlassFish. Ejecutar `clean` antes de compilar o desplegar evita reutilizar bibliotecas JSF/JSTL antiguas que permanecían en artefactos generados.

## Fase 3 — Filtrado y paginación del catálogo

- Se implementó el filtrado de artículos por clave, nombre, marca y tipo, ignorando mayúsculas y espacios externos en el criterio de búsqueda.
- Se integró el filtro con la paginación del catálogo y se fijó el tamaño de página en **3 productos**.
- Se añadieron controles de navegación y presentación de resultados en la vista del catálogo, respetando las plantillas y estilos existentes.
- Se incorporaron pruebas para coincidencias del filtro, resultados vacíos, límites de página y navegación. La suite reportó 73 comprobaciones unitarias tras ajustar el tamaño de página.
