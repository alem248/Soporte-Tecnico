# Despliegue en la nube (Railway)

Se despliegan **8 servicios** en un mismo proyecto de Railway: 3 bases MySQL (una por
microservicio) y los 5 módulos Spring Boot, todos construidos con el `Dockerfile` paramétrico
de la raíz. Los servicios se comunican por la **red privada** de Railway
(`<servicio>.railway.internal`). Solo `api-gateway` (y, para la evidencia, `eureka-server`)
tienen dominio público.

```mermaid
flowchart LR
  C[Postman / Internet] -->|https público| GW[api-gateway]
  C -.->|panel| EU[eureka-server]
  GW -->|lb:// vía Eureka| U[usuario-service] & T[tecnico-service] & K[ticket-service]
  K -->|OpenFeign + CB| U & T
  U --> DU[(MySQL usuario)]
  T --> DT[(MySQL tecnico)]
  K --> DK[(MySQL ticket)]
  U & T & K & GW -. registro .-> EU
```

## 1. Requisitos previos

1. Sube el repositorio a GitHub (rama `main`).
2. Crea una cuenta en <https://railway.com> y un proyecto vacío (**New Project → Empty Project**).

## 2. Bases de datos (3 MySQL)

1. **+ Create → Database → MySQL**. Repite 3 veces y renombra los servicios como
   `mysql-usuario`, `mysql-tecnico` y `mysql-ticket`.
2. En cada MySQL abre **Variables** y anota `MYSQLHOST`, `MYSQLPORT`, `MYSQLUSER` y
   `MYSQLPASSWORD`, más `MYSQL_PUBLIC_URL` para conectarte desde tu PC.
3. Carga el script correspondiente con MySQL Workbench, DBeaver o la consola, usando la
   conexión pública (TCP proxy) de cada base:

   | Base Railway | Script | Crea |
   |---|---|---|
   | `mysql-usuario` | `database/01-bd_usuario.sql` | `bd_usuario.usuarios` y su semilla |
   | `mysql-tecnico` | `database/02-bd_tecnico.sql` | `bd_tecnico.tecnicos` y su semilla |
   | `mysql-ticket` | `database/03-bd_ticket.sql` | `bd_ticket.tickets` y su semilla |

   ```powershell
   mysql -h <host-publico> -P <puerto-publico> -u root -p --default-character-set=utf8mb4 -e "source database/01-bd_usuario.sql"
   ```

   > En `prod` Hibernate usa `ddl-auto=validate`: **ejecuta los scripts antes** de arrancar los
   > microservicios, o no iniciarán (el esquema debe existir).

## 3. Servicios Spring Boot (5)

Para cada módulo: **+ Create → GitHub Repo →** este repositorio. Renombra el servicio con el
nombre exacto de la tabla, porque ese nombre define el host interno `<nombre>.railway.internal`.
Railway detecta el `Dockerfile` de la raíz y le pasa la variable `MODULE` como *build arg*.

### Variables por servicio

Usa las *reference variables* de Railway (`${{servicio.VARIABLE}}`) para no copiar contraseñas.

**eureka-server**

| Variable | Valor |
|---|---|
| `MODULE` | `eureka-server` |
| `SERVER_PORT` | `8761` |
| `EUREKA_HOSTNAME` | `eureka-server.railway.internal` |

**usuario-service** (igual para `tecnico-service` con `8082`, `mysql-tecnico` y `bd_tecnico`)

| Variable | Valor |
|---|---|
| `MODULE` | `usuario-service` |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SERVER_PORT` | `8081` |
| `DB_URL` | `jdbc:mysql://${{mysql-usuario.MYSQLHOST}}:${{mysql-usuario.MYSQLPORT}}/bd_usuario?useSSL=false&allowPublicKeyRetrieval=true` |
| `DB_USER` | `${{mysql-usuario.MYSQLUSER}}` |
| `DB_PASSWORD` | `${{mysql-usuario.MYSQLPASSWORD}}` |
| `EUREKA_URL` | `http://eureka-server.railway.internal:8761/eureka/` |
| `EUREKA_INSTANCE_HOSTNAME` | `usuario-service.railway.internal` |

**ticket-service**

| Variable | Valor |
|---|---|
| `MODULE` | `ticket-service` |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SERVER_PORT` | `8083` |
| `DB_URL` | `jdbc:mysql://${{mysql-ticket.MYSQLHOST}}:${{mysql-ticket.MYSQLPORT}}/bd_ticket?useSSL=false&allowPublicKeyRetrieval=true` |
| `DB_USER` / `DB_PASSWORD` | `${{mysql-ticket.MYSQLUSER}}` / `${{mysql-ticket.MYSQLPASSWORD}}` |
| `EUREKA_URL` | `http://eureka-server.railway.internal:8761/eureka/` |
| `EUREKA_INSTANCE_HOSTNAME` | `ticket-service.railway.internal` |

**api-gateway**

| Variable | Valor |
|---|---|
| `MODULE` | `api-gateway` |
| `SERVER_PORT` | `8080` |
| `EUREKA_URL` | `http://eureka-server.railway.internal:8761/eureka/` |

> **Por qué `EUREKA_INSTANCE_HOSTNAME`:** en `prod` cada microservicio se registra en Eureka
> con ese nombre DNS (`prefer-ip-address: false`). El gateway y OpenFeign llaman entonces a
> `http://usuario-service.railway.internal:8081`, que es alcanzable dentro de la red privada.
> Si falta, la aplicación no arranca (falla rápido en lugar de registrarse con un host inválido).

> **Red privada solo IPv6:** los entornos antiguos de Railway resuelven `*.railway.internal`
> únicamente por IPv6. Si ves `UnknownHostException` o `Connection refused` entre servicios,
> agrega `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv6Addresses=true` a todos los servicios Spring.

### Dominios públicos

- `api-gateway`: **Settings → Networking → Generate Domain**, puerto destino `8080`. Es la URL base de Postman.
- `eureka-server`: igual, con puerto `8761` (solo para la captura del panel).
- Los 3 microservicios **no** necesitan dominio público: se accede a ellos por el gateway.
  Para capturar `/actuator/circuitbreakers` en la nube puedes generar temporalmente un dominio a `ticket-service`.

## 4. Orden de despliegue

1. `mysql-*` (con los scripts ya cargados).
2. `eureka-server`. Espera a que el panel público muestre *No instances available*.
3. `usuario-service` y `tecnico-service`.
4. `ticket-service`.
5. `api-gateway`.

Railway reinicia los servicios si fallan. Si un microservicio arranca antes que Eureka, se
registra solo en cuanto Eureka está disponible.

## 5. Verificación

1. Panel `https://<eureka>.up.railway.app`: USUARIO-SERVICE, TECNICO-SERVICE, TICKET-SERVICE y API-GATEWAY en **UP**.
2. En Postman cambia la variable `gatewayUrl` a `https://<gateway>.up.railway.app` y `eurekaUrl`
   a la URL pública de Eureka. Luego ejecuta las carpetas 00 a 05.
3. Fallback en la nube: en `usuario-service` usa **⋮ → Remove deployment** (o *Pause*). Ejecuta la
   carpeta 06 y después vuelve a desplegarlo (**Redeploy**).

## 6. Alternativa: Render

El mismo `Dockerfile` sirve en Render (**New → Web Service → Docker**, *Docker Build Context* `.`,
y la variable `MODULE` como build arg o en *Environment*). Diferencias:

- Render inyecta `PORT`. La configuración ya lo respeta (`server.port: ${SERVER_PORT:${PORT:...}}`).
  No definas `SERVER_PORT` y usa el puerto interno en `EUREKA_URL`.
- El host interno de cada servicio aparece en **Connect → Internal** (por ejemplo `usuario-service-abcd:10000`).
  Úsalo en `EUREKA_INSTANCE_HOSTNAME` y en `EUREKA_URL`.
- MySQL no es nativo en Render: usa una base MySQL externa (Railway, Aiven, Clever Cloud) y apunta `DB_URL` a ella.

## 7. Problemas frecuentes

| Síntoma | Causa y solución |
|---|---|
| `Schema-validation: missing table` | No se ejecutó el script SQL en esa base, o `DB_URL` apunta a otra base. |
| `Could not resolve placeholder 'EUREKA_INSTANCE_HOSTNAME'` | Falta esa variable en un microservicio con perfil `prod`. |
| Gateway responde `503` | El servicio aún no aparece en Eureka (espera ~30 s) o está registrado con un host inalcanzable (revisa `EUREKA_INSTANCE_HOSTNAME`). |
| Tildes rotas en los datos semilla | Ejecuta el script con `--default-character-set=utf8mb4` (el script ya incluye `SET NAMES utf8mb4`). |
| `OutOfMemoryError` / el servicio se reinicia | Sube la memoria del servicio o agrega `JAVA_TOOL_OPTIONS=-Xmx384m`. |
