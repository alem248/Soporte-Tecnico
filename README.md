# Evaluación N.° 04: Implementación e integración de microservicios

**Sistema de soporte técnico** · **Estudiante:** Alexandra Ximena Quispe Mallqui · **Sección:** A

Java 17 · Spring Boot 3.4.5 · Spring Cloud 2024.0.1 (Eureka, Gateway, OpenFeign) · Resilience4j · Spring Data JPA / Hibernate · MySQL · Maven multi-módulo.

## Arquitectura

```mermaid
flowchart LR
  P[Postman / cliente] -->|:8080| GW[api-gateway]
  GW -->|lb://usuario-service| U[usuario-service :8081]
  GW -->|lb://tecnico-service| T[tecnico-service :8082]
  GW -->|lb://ticket-service| K[ticket-service :8083]
  K -->|OpenFeign + Circuit Breaker| U
  K -->|OpenFeign + Circuit Breaker| T
  U --> DU[(bd_usuario)]
  T --> DT[(bd_tecnico)]
  K --> DK[(bd_ticket)]
  U & T & K & GW -. registro / descubrimiento .-> E[eureka-server :8761]
```

| Módulo | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `eureka-server` | 8761 | — | Registro y descubrimiento de servicios (panel web) |
| `api-gateway` | 8080 | — | Punto de entrada único. Enruta con `lb://<servicio>` resuelto en Eureka |
| `usuario-service` | 8081 | `bd_usuario` | Usuarios (clientes) que reportan incidencias |
| `tecnico-service` | 8082 | `bd_tecnico` | Técnicos y su especialidad |
| `ticket-service` | 8083 | `bd_ticket` | Tickets (prioridad y estado). Consume usuario y técnico por OpenFeign |

Cada microservicio tiene **su propia base MySQL**. No hay tablas compartidas ni claves foráneas
entre bases: `ticket` guarda `idUsuario` e `idTecnico` como referencias lógicas y valida su
existencia contra el microservicio propietario.

### Estructura de cada microservicio

`controller` (REST) → `service` (reglas) → `repository` (Spring Data JPA) → `model` (entidades JPA).
Los controladores reciben `*Request` validados con `jakarta.validation` y devuelven `*Response`;
nunca exponen la entidad. `exception/GlobalExceptionHandler` (`@RestControllerAdvice`) da a
todos los errores el mismo cuerpo: `timestamp`, `status`, `error`, `message`, `path` y, si
aplica, `errors` por campo o `detail`.

## Comunicación entre servicios: OpenFeign + Resilience4j

**Flujo de negocio:** un ticket necesita los datos del usuario que lo reportó y del técnico asignado,
que pertenecen a otros microservicios.

- `UsuarioClient` y `TecnicoClient` (`@FeignClient(name = "usuario-service")`, etc.) no tienen URL
  fija: el nombre se resuelve en Eureka y Spring Cloud LoadBalancer elige la instancia.
- `ClienteExternoService` envuelve cada llamada con `@CircuitBreaker` y un método `fallback`.
  - Un `404` remoto es un resultado de negocio (*no existe*) y **no** cuenta como fallo del circuito.
  - Si el servicio remoto está caído, tarda o responde 5xx, se ejecuta el fallback, que devuelve
    datos de reemplazo (`"nombre": "No disponible"`) y el motivo.
  - Con ≥ 50 % de fallos en las últimas 10 llamadas (mínimo 4), el circuito se **abre** durante
    10 s. Las llamadas van directo al fallback sin esperar al servicio caído. Luego pasa a
    `HALF_OPEN`, prueba 3 llamadas y se cierra si responden.

| Operación | Servicio remoto OK | Usuario/técnico inexistente | Servicio remoto caído (fallback) |
|---|---|---|---|
| `GET /api/tickets/{id}/detalle` | `200` con usuario y técnico, `respuestaCompleta: true` | `200` con `advertencias` | **`200` con datos de reemplazo**, `respuestaCompleta: false` y `advertencias` |
| `POST` / `PUT /api/tickets` | `201` / `200` | `404` | **`503` controlado**: no se guardan referencias sin validar |

Estado del circuito: `GET http://localhost:8083/actuator/circuitbreakers` y `/actuator/circuitbreakerevents`.

## API (siempre a través del gateway: `http://localhost:8080`)

| Recurso | Endpoints |
|---|---|
| Usuarios | `GET/POST /api/usuarios`, `GET/PUT/DELETE /api/usuarios/{id}` |
| Técnicos | `GET/POST /api/tecnicos`, `GET/PUT/DELETE /api/tecnicos/{id}` |
| Tickets | `GET/POST /api/tickets`, `GET/PUT/DELETE /api/tickets/{id}`, `PATCH /api/tickets/{id}/estado`, `GET /api/tickets/{id}/detalle` (OpenFeign), `GET /api/tickets/usuario/{id}`, `/tecnico/{id}`, `/estado/{ABIERTO\|EN_PROCESO\|CERRADO}` |

Códigos: `201` crear, `200` consultar/actualizar, `204` eliminar, `400` datos inválidos (Bean
Validation, enum fuera de catálogo, tipo de parámetro incorrecto), `404` inexistente, `409` email
duplicado o ticket `CERRADO`, `503` servicio dependiente no disponible.

## Perfiles y variables de entorno

Se activa con `SPRING_PROFILES_ACTIVE` (`dev` por defecto).

| Variable | Usada por | `dev` (por defecto) | `prod` |
|---|---|---|---|
| `SERVER_PORT` / `PORT` | todos | 8761 / 8080 / 8081 / 8082 / 8083 | igual, o el `PORT` que asigne la plataforma |
| `DB_URL` | 3 microservicios | `jdbc:mysql://localhost:3306/bd_<servicio>?...` | **obligatoria** |
| `DB_USER` / `DB_PASSWORD` | 3 microservicios | `root` / `root` | **obligatorias** |
| `EUREKA_URL` | microservicios y gateway | `http://localhost:8761/eureka/` | URL interna de Eureka |
| `EUREKA_INSTANCE_HOSTNAME` | 3 microservicios | — (se registra por IP) | **obligatoria**: host interno del servicio |
| `EUREKA_HOSTNAME` | eureka-server | `localhost` | host interno de Eureka |

| Comportamiento | `dev` | `prod` |
|---|---|---|
| Esquema JPA | `ddl-auto=update` | `ddl-auto=validate` (el esquema lo crean los scripts SQL) |
| SQL en consola | `show-sql: true` | `false` |
| Detalle de `/actuator/health` | `always` | `never` |
| Registro en Eureka | por IP | por nombre DNS (`EUREKA_INSTANCE_HOSTNAME`) |

Credenciales locales con XAMPP (root sin contraseña): `DB_PASSWORD=` vacío.

## Scripts SQL

`database/01-bd_usuario.sql`, `02-bd_tecnico.sql` y `03-bd_ticket.sql` crean cada base, su tabla
(DDL) y los datos semilla (3 usuarios, 3 técnicos y 4 tickets que los referencian). Son
idempotentes (`IF NOT EXISTS` / `INSERT IGNORE`) y funcionan en MySQL 8 y MariaDB 10.4+.

```powershell
& "C:\xampp\mysql\bin\mysql.exe" -uroot --default-character-set=utf8mb4 -e "source database/01-bd_usuario.sql; source database/02-bd_tecnico.sql; source database/03-bd_ticket.sql"
```

## Ejecución local

### Opción A: Maven (orden de arranque)

1. MySQL activo con los scripts cargados (comando anterior).
2. Compilar: `mvn clean package -DskipTests`
3. Una terminal por módulo, **en este orden**:

```powershell
java -jar eureka-server\target\eureka-server-1.0.0.jar
```
```powershell
java -jar usuario-service\target\usuario-service-1.0.0.jar
```
```powershell
java -jar tecnico-service\target\tecnico-service-1.0.0.jar
```
```powershell
java -jar ticket-service\target\ticket-service-1.0.0.jar
```
```powershell
java -jar api-gateway\target\api-gateway-1.0.0.jar
```

4. Abrir <http://localhost:8761> y esperar a que aparezcan los 4 clientes en **UP** (~30 s).
5. Probar por el gateway, por ejemplo `GET http://localhost:8080/api/tickets/1/detalle`.

Para probar el perfil `prod` en local (PowerShell):

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"; $env:DB_URL="jdbc:mysql://localhost:3306/bd_usuario?useSSL=false&allowPublicKeyRetrieval=true"; $env:DB_USER="root"; $env:DB_PASSWORD=""; $env:EUREKA_INSTANCE_HOSTNAME="localhost"; java -jar usuario-service\target\usuario-service-1.0.0.jar
```

### Opción B: Docker Compose

```powershell
docker compose up -d --build
```

Levanta MySQL (carga los scripts de `database/` al crear el volumen), Eureka, el gateway y los 3
microservicios. Para simular la caída: `docker compose stop usuario-service`. Para volver:
`docker compose start usuario-service`.

## Pruebas con Postman

Importa `postman/Evaluacion04-Microservicios.postman_collection.json`. Las variables `gatewayUrl`,
`eurekaUrl` y `ticketServiceUrl` apuntan a localhost. Los ids creados se guardan solos.

| Carpeta | Contenido |
|---|---|
| 00 Eureka y Gateway | Servicios registrados en **UP** y rutas `lb://` del gateway |
| 01-03 CRUD | Usuarios, técnicos y tickets completos **por el puerto 8080** |
| 04 OpenFeign | `/detalle` (ticket + usuario + técnico), `404` vía Feign, circuitos `CLOSED` |
| 05 Validaciones y errores | `400` (campos, enum, tipo de id), `404`, `409` |
| 06 Circuit Breaker (manual) | Con `usuario-service` detenido: fallback `200`, circuito `OPEN`, `503` controlado, recuperación |
| 07 Limpieza | `DELETE` → `204` y comprobación `404` |

Ejecuta 00 a 05 con el Runner, luego la 06 siguiendo su descripción y al final la 07.

**Simular la caída del servicio dependiente**

1. Flujo normal: `GET /api/tickets/1/detalle` → `respuestaCompleta: true`; `/actuator/circuitbreakers` → `CLOSED`.
2. Detén `usuario-service` (Ctrl+C en su terminal o `docker compose stop usuario-service`).
3. Repite el detalle 5 veces: siempre `200`, `usuario.nombre = "No disponible"`, con la advertencia.
   El log de `ticket-service` muestra `WARN ... Fallback usuario-service`.
4. `/actuator/circuitbreakers` → `usuarioService: OPEN`. Ahora la advertencia dice *circuit breaker ABIERTO*.
5. `POST /api/tickets` → `503` controlado. `tecnico-service` sigue respondiendo normalmente.
6. Levanta `usuario-service`, espera ~20 s y repite el detalle: `respuestaCompleta: true` y el circuito vuelve a `CLOSED`.

La ejecución real de estas pruebas (31 verificaciones del flujo normal, 8 con el servicio caído,
la recuperación y la colección de Postman: 67 tests OK más la carpeta 06) está en
[`evidencias/pruebas-eval04.txt`](evidencias/pruebas-eval04.txt).

## Despliegue y evidencias

- Guía paso a paso para la nube (Railway, con notas para Render): [`docs/DESPLIEGUE-RAILWAY.md`](docs/DESPLIEGUE-RAILWAY.md)
- Checklist de capturas de pantalla requeridas: [`docs/CHECKLIST-CAPTURAS.md`](docs/CHECKLIST-CAPTURAS.md)

## Entregables

| Entregable | Ubicación |
|---|---|
| 3 microservicios | `usuario-service/`, `tecnico-service/`, `ticket-service/` |
| Servidor de descubrimiento | `eureka-server/` |
| API Gateway | `api-gateway/` |
| OpenFeign | `ticket-service/.../client/`, `service/ClienteExternoService.java` |
| Resilience4j | `ClienteExternoService.java` y `resilience4j.*` en `ticket-service/src/main/resources/application.yml` |
| Perfiles dev/prod | `*/src/main/resources/application.yml` |
| Scripts SQL (DDL y semilla) | `database/` |
| Colección Postman | `postman/Evaluacion04-Microservicios.postman_collection.json` |
| Contenedores | `Dockerfile`, `docker-compose.yml` |

## Guion breve para la sustentación

**¿Por qué Eureka?** Los servicios no conocen las direcciones de los demás: se registran con su
nombre (`spring.application.name`) y el gateway y Feign los buscan por ese nombre. Si una
instancia cambia de IP o se agrega otra, nadie modifica configuración.

**¿Qué aporta el gateway?** Un único punto de entrada (8080). Los clientes no conocen los
puertos internos, y el enrutamiento `lb://` balancea entre las instancias registradas.

**¿Por qué el fallback no oculta todo con un 200?** Porque depende de la operación. Consultar un
ticket puede degradarse y mostrar lo que sí se tiene. Crear o actualizar un ticket con un
usuario que no se pudo validar rompería la consistencia, así que responde `503` controlado.

**¿Por qué el estado del circuito no afecta a `/actuator/health`?** Si un circuito abierto marcara
`ticket-service` como DOWN, Eureka lo sacaría del balanceo y el gateway dejaría de enviarle tráfico.
La caída de `usuario-service` se convertiría en caída total de tickets: justo la cascada que el
circuit breaker debe evitar.
