# Proyecto UII — SOFT W-LEARN

Aplicación web de catálogo de software desarrollada originalmente con JavaServer Faces y actualizada para Java 17 y Jakarta EE. Permite consultar productos, filtrar el catálogo, recorrerlo en páginas de tres productos, iniciar sesión como administrador y realizar operaciones de alta, modificación y baja lógica.

## Tecnologías

- Java 17.
- Jakarta Faces 4 y Jakarta EE 10.
- Eclipse GlassFish 7.1.1 (servidor usado para compilar y desplegar el proyecto).
- Apache Ant 1.10 o posterior.
- PostgreSQL. El entorno local se probó con PostgreSQL 16.
- Controlador JDBC PostgreSQL incluido en `proyectoUII/web/WEB-INF/lib/`.

El proyecto usa Ant; no tiene `pom.xml` ni se compila con Maven.

## Requisitos

1. JDK 17 instalado y `JAVA_HOME` apuntando a ese JDK.
2. GlassFish 7.1.1 instalado. `GF_HOME` debe apuntar a la carpeta `glassfish` que contiene `bin/` y `modules/`.
3. Apache Ant instalado y disponible como `ant` en `PATH`.
4. PostgreSQL en ejecución, con la base `tiendasw` accesible en `localhost:5432`.

El proyecto configura `--release 17` y usa las APIs Jakarta del GlassFish indicado para compilar. Para usar otro servidor, debe ser compatible con Jakarta EE 10 y proporcionar las APIs web Jakarta correspondientes.

## Preparar PostgreSQL

Los scripts de esquema y datos están en `script/`. Desde la raíz del repositorio, crea la base con la codificación que esperan los datos iniciales:

```bash
sudo -u postgres psql -c "CREATE DATABASE tiendasw WITH ENCODING 'LATIN1' TEMPLATE template0 LC_COLLATE 'C' LC_CTYPE 'C';"
sudo -u postgres psql -d tiendasw < script/creacion.sql
sudo -u postgres env PGCLIENTENCODING=LATIN1 psql -d tiendasw < script/llenado.sql
```

`creacion.sql` crea las tablas, el rol PostgreSQL y sus permisos. `llenado.sql` agrega los productos y usuarios de prueba. Estos comandos son para una base nueva; no vuelvas a ejecutarlos sobre una base ya creada sin limpiar o respaldar sus datos.

La aplicación usa actualmente esta conexión, definida en `proyectoUII/src/java/modelo/AccesoDatos.java`:

| Parámetro | Valor local |
| --- | --- |
| URL JDBC | `jdbc:postgresql://localhost/tiendasw` |
| Usuario de base de datos | `usrtiendasw` |
| Contraseña de base de datos | `usrtiendasw` |

Si cambias el host, puerto, base o credenciales, actualiza esa configuración antes de ejecutar la aplicación. Las credenciales incluidas son valores de desarrollo; cámbialas antes de usar el sistema en un entorno compartido o de producción.

## Configurar Java y GlassFish

Ejemplo para Linux; ajusta `GF_HOME` a la ubicación de tu instalación:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export GF_HOME="$HOME/Descargas/web-7.1.1/glassfish7/glassfish"
export PATH="$JAVA_HOME/bin:$GF_HOME/bin:$PATH"
cd /ruta/al/Proyecto/proyectoUII
```

GlassFish debe tener el dominio `domain1` iniciado para desplegar:

```bash
asadmin start-domain domain1
```

Si el dominio ya está iniciado, no hace falta ejecutar ese comando de nuevo.

## Compilar y desplegar

Desde `proyectoUII/`, genera el WAR con:

```bash
ant -Duser.properties.file=/dev/null \
    -Dplatforms.default_platform.home="$JAVA_HOME" \
    -Dj2ee.server.home="$GF_HOME" \
    clean dist
```

El archivo generado queda en `proyectoUII/dist/proyectoUII.war`.

Para desplegarlo en GlassFish:

```bash
ant -Duser.properties.file=/dev/null \
    -Dplatforms.default_platform.home="$JAVA_HOME" \
    -Dj2ee.server.home="$GF_HOME" \
    clean run-deploy
```

El contexto de la aplicación es `/proyectoUII`. Abre `http://localhost:8080/proyectoUII/faces/index.xhtml` o el catálogo directamente en `http://localhost:8080/proyectoUII/faces/consultarCatalogo.xhtml`.

Ejecuta `clean` antes de cada compilación o despliegue: el repositorio conserva artefactos históricos dentro de `build/`, incluidos JAR antiguos de JSF/JSTL. Limpiar evita que Ant los vuelva a incluir en el WAR y provoquen errores de carga en GlassFish.

## Ejecutar las pruebas

Con `JAVA_HOME` y `GF_HOME` configurados, ejecuta desde `proyectoUII/`:

```bash
ant -Duser.properties.file=/dev/null \
    -Dplatforms.default_platform.home="$JAVA_HOME" \
    -Dj2ee.server.home="$GF_HOME" \
    clean test
```

Ant compila la aplicación con `--release 17` y ejecuta `test/modelo/jbs/PruebasUnitariasMigracion.java`. Las pruebas cubren validadores, sesión y autorización, además de filtrado y paginación del catálogo. No requieren que GlassFish esté ejecutándose ni consultan PostgreSQL; sí requieren que `GF_HOME` señale al servidor para resolver las APIs Jakarta de compilación.

## Credenciales de prueba

Después de cargar `script/llenado.sql`, el acceso de administrador de la aplicación es:

| Rol | Usuario | Contraseña |
| --- | --- | --- |
| Administrador | `admin` | `123456` |

Estas son credenciales de la aplicación web, distintas del usuario y la contraseña de PostgreSQL.

El script también intenta crear un cliente, pero actualmente las claves no coinciden: inserta `opp026` en `usuario` y `opp` en `cliente`. Por la clave foránea y la consulta de autenticación, ese cliente no queda disponible para iniciar sesión. Corrige ambas claves para probar el rol cliente.

## Estructura del repositorio

- `proyectoUII/src/java/`: modelos, acceso a datos, validadores y beans CDI.
- `proyectoUII/web/`: vistas XHTML, plantillas Facelets, estilos y recursos web.
- `proyectoUII/test/`: pruebas unitarias ejecutadas por Ant.
- `script/creacion.sql`: esquema y rol de base de datos.
- `script/llenado.sql`: datos iniciales y usuarios de prueba.
- `diagnostico.md`: diagnóstico técnico y plan de migración.
