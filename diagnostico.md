La compilación actual no está configurada para Java 17 ni para GlassFish:
- [build.xml] delega la compilación al script generado de NetBeans, nbproject/build-impl.xml. [project.xml] identifica un proyecto web de NetBeans y declara Ant 1.6.5 como mínimo; depende de bibliotecas registradas en el entorno de NetBeans, no de dependencias versionadas en el repositorio.
- [project.properties (line 34)] declara j2ee.platform=1.6-web, j2ee.server.type=Tomcat y un classpath de Tomcat (catalina, servlet-api.jar, JSP y EL). Es una configuración Java EE/Tomcat antigua, no sirve como classpath objetivo de GlassFish Jakarta EE.
- La misma configuración apunta a platform.active=JDK_1.6 y fija javac.source=1.6 / javac.target=1.6. JDK 17 ya no acepta source/target 6. Para el objetivo indicado habrá que compilar con --release 17 —la opción recomendada por javac para fijar lenguaje, bytecode y APIs de Java— y actualizar el harness de Ant/NetBeans para que realmente pase esa opción. Documentación de javac 17
- endorsed.classpath apunta a javaee-endorsed-api-6.0 /nbproject/project.properties. Es una configuración obsoleta: el mecanismo de endorsed standards se eliminó en JDK 9. Referencia de OpenJDK
- Las referencias libs.jsf20.classpath y libs.jstl11.classpath no fijan versiones en el repositorio. Además, los JAR encontrados en build/web/WEB-INF/lib revelan JSF 2.1, JSTL 1.1.2 y PostgreSQL JDBC 9.1. Esas bibliotecas son de la era javax y deben sustituirse por versiones Jakarta compatibles. Evitar empaquetar una implementación JSF antigua junto con la implementación del servidor.
- El driver PostgreSQL 9.1 es muy antiguo; hay que reemplazarlo por un driver JDBC actual compatible con Java 17. No es una migración de javax a jakarta.
- Para el servidor descrito, GlassFish 7.1.1 es una referencia compatible: se indica Java 17 como mínimo y Jakarta EE 10. Jakarta Faces 4 forma parte de esa generación; por eso satisface el requisito de Faces 3 o superior.

[web.xml] usa el esquema Java EE web-app 3.0.  
javax.faces.PROJECT_STAGE debe pasar a jakarta.faces.PROJECT_STAGE, y javax.faces.webapp.FacesServlet a jakarta.faces.webapp.FacesServlet. Se debe adoptar el esquema y nivel de Jakarta Servlet correspondiente al servidor.
Hay 16 XHTML con los URI antiguos de HTML, Core y Facelets (http://java.sun.com/jsf/...), y seis que declaran JSTL Core bajo http://java.sun.com/jsp/jstl/core. Al usar Jakarta Faces 4 y Jakarta Tags, corresponde revisar esas declaraciones para usar los URI modernos (jakarta.faces.html, jakarta.faces.core, jakarta.faces.facelets y jakarta.tags.core).


Identificado y EdicionArticulo implementan Serializable, pero contienen objetos Usuario/Cliente y Articulo, que no lo implementan. Como @SessionScoped de CDI es un ámbito pasivante, habrá que resolver la serialización de esos campos y sus objetos relacionados.

EdicionArticulo.almacena() conserva las tres operaciones: alta, modificación y eliminación lógica (Articulo.eliminar() actualiza bajaLogica = 1; el catálogo consulta solo artículos activos).

La pantalla oculta botones según el rol, pero la acción almacena() no valida que el usuario sea administrador. Además, el filtro FiltroAcceso no aparece configurado en web.xml.

Actualizar las declaraciones de etiquetas Faces en las plantillas y vistas: h a jakarta.faces.html, f a jakarta.faces.core y ui a jakarta.faces.facelets. Actualizar JSTL Core c a jakarta.tags.core donde se usa. Jakarta Faces 4 recomienda estos URI modernos; los URI java.sun.com existentes están estabilizados para compatibilidad.

revisar primero menu.xhtml y el login.xhtml compartido: ambos muestran u ocultan el formulario y las acciones de sesión. Mantener los nombres EL actuales al registrar los beans CDI.
Unificar expresiones de condición de JSF como rendered en #{...}. Hay una mezcla de ${...} y #{...}; las condiciones del catálogo, login y menú dependen del estado de la sesión.
Revisar los <c:choose>, <c:when> y <c:if> que controlan partes dinámicas de las vistas. JSTL toma decisiones al construir la vista; para condiciones que cambian con login, rol u operación, conviene usar componentes JSF con rendered o ui:fragment, para que la condición se evalúe dentro del ciclo de JSF.
En el catálogo, conservar las acciones que pasan la operación y clave del artículo a oEdicion. En la vista de edición, conservar la navegación para agregar, modificar o eliminar. Las condiciones actuales en esas páginas solo controlan lo que se muestra: no reemplazan la autorización en el bean.
Auditar las vistas duplicadas consultarCatalogo_1.xhtml y _2.xhtml. _2 usa nombres de propiedad y resultados de navegación distintos a los del bean actual, por lo que no debe asumirse que es una copia funcional de la vista principal.
Las plantillas plantilla.xhtml y plantillaIndex.xhtml contienen los layouts base e incluyen otras plantillas. Actualizar también las declaraciones de namespace de top, bottom, pie, right, menu y encabezado, aunque algunas sean principalmente contenido estático.