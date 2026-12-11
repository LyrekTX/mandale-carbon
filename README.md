# Mandale Carbón · APF3

Aplicación web Java 21, Spring Boot, Thymeleaf y SQL Server para gestionar catálogo, clientes, pedidos y cobros. Toma como referencia la separación Controller / Service / Repository / Entity del proyecto `demo.zip`, adaptada al restaurante y al esquema `bd_mandale_carbon`.

## Alcance funcional implementado

- CRUD de productos con categoría, precio, stock, estado y validación. “Eliminar” pausa el producto para conservar el historial de pedidos.
- Carga opcional de fotos JPG/PNG para productos; se guardan en `uploads/productos` y se muestran en la carta y el detalle.
- CRUD de clientes con validación de nombre, correo y teléfono.
- Catálogo web leído de SQL Server.
- Registro de pedidos por el mesero, detalles de producto y cambio de estado.
- Registro de cobros y comprobantes.
- Dashboard y reportes de ventas leídos desde la base, con filtro por fechas.
- Inicio de sesión del personal validado con BCrypt; el gerente puede abrir todos los paneles y cada otro rol accede a su área.
- Presentación renovada del sitio público inspirada en el ZIP de referencia, con catálogo conectado a SQL Server y accesos directos a carta, reservas, cuenta y portal del equipo.
- Registro e inicio de sesión de clientes con contraseña BCrypt, vinculando pedidos de clientes registrados a su cuenta.
- Alta de cuentas de personal por rol (mesero, cocina, cajero y repartidor) desde el panel del gerente.
- Panel de estado del sistema para gerencia con disponibilidad SQL Server, memoria JVM, tiempo activo y estado del último respaldo.
- Protección CSRF en formularios, cierre de sesión por POST, rotación de sesión al autenticar y eventos de acceso registrados en formato estructurado.
- Respaldo SQL Server manual desde gerencia y respaldo diario programado a las 02:00, con archivos persistidos en `backups/` al usar Docker Compose.
- Selector de tema claro/nocturno guardado en el navegador.
- Búsqueda de clientes que ignora mayúsculas, espacios extremos y tildes, implementada con Apache Commons Lang (`StringUtils.stripAccents`).
- Entidades y repositorios JPA/Spring Data para productos, categorías, clientes, pedidos y sus detalles, roles, usuarios y ventas. El registro de cobros sigue usando `JdbcTemplate` con transacción SQL.

Las reservas, el inventario básico de ingredientes e insumos y el reparto están conectados a SQL Server. La gestión de recetas, la facturación electrónica y los pagos electrónicos no forman parte de esta versión.

## Arquitectura

La interfaz Thymeleaf sigue MVC con controladores Spring MVC. Los servicios concentran reglas de negocio y los repositorios actúan como DAO: Spring Data JPA para entidades y `JdbcTemplate` para consultas operativas. El diagrama y el detalle de responsabilidades están en `docs/arquitectura.md`.

## Base de datos

Ejecuta `database/01_create_mandale_carbon.sql` en SQL Server Management Studio para crear la base y sus tablas, relaciones e índices. Si tu base ya existía antes de agregar la carga de fotos, ejecuta también `database/06_producto_imagen.sql`. Los scripts con usuarios y datos de demostración se conservan en la copia local, pero se excluyen del repositorio público porque contienen hashes de acceso; crea las cuentas de personal desde gerencia en la instancia publicada.

Para iniciar la aplicación localmente en PowerShell, copia y pega este bloque. PowerShell te pedirá las contraseñas para no guardarlas en el repositorio:

```powershell
$env:MC_DB_URL = "jdbc:sqlserver://localhost:1433;databaseName=bd_mandale_carbon;encrypt=true;trustServerCertificate=true"
$env:MC_DB_USER = "sa"
$env:MC_DB_PASSWORD = Read-Host "Contraseña del usuario SQL Server"
$env:MC_ADMIN_EMAIL = "gerente@mandalecarbon.local"
$env:MC_ADMIN_PASSWORD = Read-Host "Contraseña para gerencia"
mvn spring-boot:run
```

Luego abre `http://localhost:8080` para ver el sitio público; puedes consultar la carta y navegar sin iniciar sesión. Usa **Ingresar** para la cuenta de cliente o **Personal** para el equipo. La cuenta de gerencia usa el valor de `MC_ADMIN_PASSWORD` que ingreses en PowerShell. No reutilices contraseñas locales en una instancia pública.

Al iniciar, si el correo administrador no existe, la app lo crea con rol GERENTE y almacena la contraseña con BCrypt.

## Ejecutar localmente

Con Java 21, Maven y SQL Server disponibles, define las variables anteriores y ejecuta:

```powershell
mvn spring-boot:run
```

Abre `http://localhost:8080` para el sitio público. El portal del personal está en `http://localhost:8080/acceso`.

## Pruebas automatizadas

Ejecuta `mvn test` para correr las pruebas unitarias. Las pruebas de servicios usan Mockito y no requieren una conexión a SQL Server. Cubren la activación y desactivación de clientes, la búsqueda sin tildes, los filtros de la lista y las validaciones iniciales de pedidos para los canales configurados.

Las pruebas iniciales se añadieron después de implementar sus funcionalidades. La mejora de búsqueda sin tildes sí siguió TDD: primero se añadió la prueba, se confirmó que fallaba y luego se implementó la regla hasta que pasó.

## Documentación Javadoc

Con un JDK 21 o superior y después de ejecutar Maven al menos una vez, genera la documentación con:

```powershell
.\docs\generar-javadoc.ps1
```

Abre `docs/javadoc/index.html` para consultar la documentación de paquetes, servicios, controladores, modelos y repositorios.

## Ejecutar en contenedores

1. Crea un archivo `.env` local con los valores `MSSQL_SA_PASSWORD`, `MC_ADMIN_EMAIL` y `MC_ADMIN_PASSWORD`. El archivo no se publica.
2. Inicia solo SQL Server: `docker compose up -d sqlserver`.
3. Espera a que el contenedor esté saludable y ejecuta `database/01_create_mandale_carbon.sql` desde SSMS conectado a `localhost,1433`. Si necesitas datos de muestra, usa la copia local del script de demostración; no la subas al repositorio público.
4. Inicia la aplicación: `docker compose up -d --build app`.
5. Abre `http://localhost:8080` para ver la página pública sin iniciar sesión.

El estado del servicio se revisa en el panel **Sistema y respaldos** de gerencia. En Docker, los respaldos SQL Server se guardan en la carpeta `backups/` del proyecto; el servidor debe tener permisos de escritura en esa carpeta.

Las imágenes subidas desde el formulario de producto quedan en `uploads/productos/`. Docker Compose monta esa carpeta para conservarlas al reconstruir el contenedor. Los archivos admitidos son JPG y PNG de hasta 5 MB.

La base usa el volumen `mandale-sql-data`. Conserva el archivo `.env` privado.

## Publicar en Azure y Render

La guía de preparación, los pasos de publicación y los scripts compatibles con Azure SQL están en [`docs/publicar-azure-render.md`](docs/publicar-azure-render.md). `render.yaml` configura Render y el servidor de la aplicación acepta el puerto asignado por cada plataforma mediante `PORT`.

## Estructura

- `src/main/java/.../controller`: rutas web y formularios.
- `src/main/java/.../service`: reglas de negocio y validación.
- `src/main/java/.../repository`: Spring Data JPA y acceso JDBC para pedidos/cobros.
- `src/main/java/.../model`: entidades persistentes y modelos de interfaz.
- `src/main/resources/templates`: vistas Thymeleaf existentes y módulos de gestión.
- `database`: creación de esquema SQL Server.
- `Dockerfile`, `docker-compose.yml`: empaquetado y ejecución local en contenedores.

Para esta entrega APF3, la consigna pide evidenciar MVC, TDD, DAO, SOLID, seguridad, al menos una librería de apoyo, Git/GitHub, avances versionados y una sustentación. La ejecución con Docker es una opción local adicional; no sustituye la publicación ni las evidencias de GitHub.

