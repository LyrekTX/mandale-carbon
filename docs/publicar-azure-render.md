# Publicar Mándale Carbón en Azure y Render

La aplicación usa SQL Server. Para publicar las dos instancias, usa una sola base de datos Azure SQL compartida; Render no puede ejecutar el contenedor SQL Server del `docker-compose.yml` como su base administrada.

## 1. Preparar Azure SQL

1. En Azure, crea un servidor lógico de SQL y una base de datos llamada `bd_mandale_carbon`.
2. Conecta SQL Server Management Studio (SSMS) directamente a esa base y ejecuta `database/azure/01_schema.sql`.
3. Si el proyecto existente aún no tiene la columna de imagen, ejecuta también `database/azure/06_producto_imagen.sql`.
4. Crea una cuenta SQL para la aplicación y guarda su usuario y clave. Azure SQL no acepta `sa`.
5. En la configuración de red del servidor Azure SQL, permite la IP de tu equipo para ejecutar los scripts. Para Render, agrega las direcciones de salida que muestra el panel del servicio en **Connect → Outbound**. Render puede usar cualquiera de los rangos mostrados, así que hay que permitirlos todos.

Cadena JDBC para ambos servicios (reemplaza `<servidor>`):

```text
jdbc:sqlserver://<servidor>.database.windows.net:1433;databaseName=bd_mandale_carbon;encrypt=true;trustServerCertificate=false;hostNameInCertificate=*.database.windows.net;loginTimeout=30
```

Los scripts dentro de `database/azure/` son versiones para ejecutar con la base `bd_mandale_carbon` ya seleccionada en SSMS; los scripts originales de `database/` siguen siendo para SQL Server local. La carga de datos de demostración permanece solo en tu copia local y no se publica en GitHub porque incluye hashes de acceso.

## 2. Publicar en Azure Container Apps

Necesitas Azure CLI instalado y una sesión iniciada (`az login`). Desde la carpeta raíz del proyecto ejecuta:

```powershell
az extension add --name containerapp --upgrade
az containerapp up --name mandale-carbon --resource-group rg-mandale-carbon --location brazilsouth --source . --ingress external --target-port 8080
```

En Azure Portal abre **Container Apps → mandale-carbon → Secrets** y crea estos secretos: `db-password` y `admin-password`. Luego, en **Containers → Environment variables**, configura:

| Variable | Valor |
|---|---|
| `MC_DB_URL` | La cadena JDBC de arriba con el servidor real |
| `MC_DB_USER` | El usuario SQL de la aplicación |
| `MC_DB_PASSWORD` | Referencia al secreto `db-password` |
| `MC_ADMIN_EMAIL` | Correo de gerencia que quieras usar |
| `MC_ADMIN_PASSWORD` | Referencia al secreto `admin-password` |
| `MC_BACKUP_CRON` | `-` |

Guarda y reinicia/revisa la revisión de la aplicación. Azure Container Apps publicará una URL HTTPS. El puerto por defecto es 8080.

## 3. Publicar en Render

1. Sube este proyecto al repositorio GitHub y no incluyas `.env`, los scripts de cuentas demo ni claves reales.
2. En Render selecciona **New → Blueprint** y conecta ese repositorio. Render leerá `render.yaml` y creará el servicio Docker.
3. Completa los valores que Render solicita para `MC_DB_URL`, `MC_DB_USER`, `MC_DB_PASSWORD`, `MC_ADMIN_EMAIL` y `MC_ADMIN_PASSWORD`.
4. En Azure SQL permite todos los rangos de salida que aparecen en Render en **Connect → Outbound** para este servicio.

`render.yaml` reserva un disco persistente para las fotos de productos y configura un servicio **Standard**. Ambos pueden generar cargos; revisa el precio en Render antes de confirmar la creación. La base Azure SQL también es un recurso facturable.

## Consideraciones de publicación

- Usa claves propias y largas para SQL y gerencia. No publiques las contraseñas ni hashes de cuentas de demostración.
- Azure SQL realiza sus propios respaldos administrados. `MC_BACKUP_CRON=-` evita que la app intente generar archivos `.bak` con `BACKUP DATABASE`, una operación que no se hace desde Azure SQL Database.
- El disco de Render conserva fotos subidas. El contenedor de Azure Container Apps no conserva archivos locales tras reemplazos o reinicios; las imágenes de productos subidas allí se deben volver a cargar. Para persistirlas también en Azure, habría que conectar almacenamiento de blobs o archivos.
- El servicio de Azure y el de Render comparten los mismos clientes, productos, pedidos y reservas porque apuntan a una sola base. Para una demostración, evita que ambos servicios reciban pedidos al mismo tiempo.
- Render requiere el repositorio GitHub vinculado. La carpeta local de esta entrega no tiene metadatos Git, por lo que primero hay que crear/vincular el repositorio.
