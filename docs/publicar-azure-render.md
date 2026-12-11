# Publicar Mándale Carbón en Azure y Render

Esta guía contempla los niveles gratuitos para una demostración. “Gratis” tiene límites de uso y algunos recursos auxiliares pueden generar cargos; revisa el costo estimado en Azure antes de confirmar cada recurso.

## 1. Preparar Azure SQL

1. En Azure, crea una base de datos nueva con la oferta **Azure SQL Database Free** (no una base de datos estándar/serverless con pago por uso). Si el portal ofrece la opción, elige pausar la base cuando alcance el límite gratuito para evitar sobrecostos.
2. Crea un servidor lógico SQL y una base llamada `bd_mandale_carbon`.
3. Conecta SQL Server Management Studio (SSMS) directamente a esa base y ejecuta `database/azure/01_schema.sql`.
4. Si el proyecto existente aún no tiene la columna de imagen, ejecuta también `database/azure/06_producto_imagen.sql`.
5. Crea una cuenta SQL para la aplicación y guarda su usuario y clave. Azure SQL no acepta `sa`.
6. En la configuración de red del servidor Azure SQL, permite la IP de tu equipo para ejecutar los scripts. Para Render, agrega las direcciones de salida que muestra el panel del servicio en **Connect → Outbound**. Render puede usar cualquiera de los rangos mostrados, así que hay que permitirlos todos.

La oferta gratuita de Azure SQL tiene límites mensuales (cómputo y almacenamiento) y no está disponible en todas las suscripciones; por ejemplo, Azure for Students Starter no es compatible. En la opción de creación configura el comportamiento al alcanzar el límite para pausar en vez de permitir cargos adicionales.

Cadena JDBC para ambos servicios (reemplaza `<servidor>`):

```text
jdbc:sqlserver://<servidor>.database.windows.net:1433;databaseName=bd_mandale_carbon;encrypt=true;trustServerCertificate=false;hostNameInCertificate=*.database.windows.net;loginTimeout=30
```

Los scripts dentro de `database/azure/` son versiones para ejecutar con la base `bd_mandale_carbon` ya seleccionada en SSMS; los scripts originales de `database/` siguen siendo para SQL Server local. La carga de datos de demostración permanece solo en tu copia local y no se publica en GitHub porque incluye hashes de acceso.

## 2. Publicar en Azure Container Apps

Container Apps en el plan **Consumption** incluye una asignación mensual gratuita de cómputo y solicitudes por suscripción; el consumo que exceda esos límites y otros recursos se puede cobrar. Configura el escalado mínimo en cero si la aplicación no necesita estar siempre activa.

El comando `az containerapp up --source .` compila la app y, si no especificas un registro, también crea Azure Container Registry. Ese registro puede generar cargos por separado. No ejecutes el comando esperando que todo sea gratis: revisa los recursos que va a crear y los precios antes de continuar. Azure Container Apps, Azure SQL, el registro de imágenes y el workspace de Log Analytics son recursos separados.

Necesitas Azure CLI instalado y una sesión iniciada (`az login`). El ejemplo anterior de despliegue local se conserva como referencia, pero puede crear recursos facturables:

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

Guarda y revisa la revisión de la aplicación. Azure Container Apps publicará una URL HTTPS. El puerto por defecto es 8080.

## 3. Publicar en Render

1. En Render selecciona **New → Blueprint** y conecta este repositorio GitHub. Render leerá `render.yaml` y creará un servicio Docker **Free**.
2. Completa los valores que Render solicita para `MC_DB_URL`, `MC_DB_USER`, `MC_DB_PASSWORD`, `MC_ADMIN_EMAIL` y `MC_ADMIN_PASSWORD`.
3. En Azure SQL permite todos los rangos de salida que aparecen en Render en **Connect → Outbound** para este servicio.

El plan gratuito de Render duerme el servicio después de 15 minutos sin tráfico; la primera visita después puede tardar cerca de un minuto en cargar. Su sistema de archivos es temporal: las fotos que subas desde el panel de productos se pierden cuando el servicio se reinicia, se vuelve a desplegar o se duerme. Las fotos que ya vienen con el proyecto seguirán disponibles.

## Consideraciones

- Usa claves propias y largas para SQL y gerencia. No publiques contraseñas ni hashes de cuentas de demostración.
- Azure SQL administra sus propios respaldos. `MC_BACKUP_CRON=-` evita que la app intente generar archivos `.bak` con `BACKUP DATABASE`, operación que no se realiza desde Azure SQL Database.
- Los archivos subidos en el contenedor de Azure Container Apps tampoco son almacenamiento persistente. Para conservar imágenes subidas necesitas un servicio de almacenamiento independiente, que puede tener costo.
- Los servicios de Azure y Render comparten clientes, productos, pedidos y reservas porque apuntan a una sola base. Para una demostración, evita que ambos servicios reciban pedidos al mismo tiempo.
- El repositorio GitHub contiene el código publicable. La carga de datos de demostración con credenciales queda en tu copia local.
