# Laboratorio 17: Sistema de soporte técnico

**Estudiante:** Alexandra Ximena Quispe Mallqui · **Sección:** A
Implementación académica con Java 17, Spring Boot 3 y Maven.

## Arquitectura

```mermaid
flowchart LR
  P[Postman / cliente REST] --> U[Usuario service :8081]
  P --> T[Técnico service :8082]
  P --> K[Ticket service :8083]
  K -->|valida existencia del usuario| U
  K -->|valida existencia del técnico| T
  U --> DBU[(MySQL bd_usuario)]
  T --> DBT[(MySQL bd_tecnico)]
  K --> DBK[(MySQL bd_ticket)]
```

Los tres servicios son aplicaciones Maven desplegables por separado, cada una con su propio puerto y su propia base de datos MySQL. No hay claves foráneas entre bases: `ticket` guarda `idUsuario` e `idTecnico` como referencias lógicas y comprueba su existencia contra los servicios propietarios por REST antes de guardar.

| Servicio | Puerto | Base de datos | Entidades |
| --- | --- | --- | --- |
| `usuario-service` | 8081 | `bd_usuario` | `Usuario` |
| `tecnico-service` | 8082 | `bd_tecnico` | `Tecnico` |
| `ticket-service` | 8083 | `bd_ticket` | `Ticket` (`Prioridad`, `EstadoTicket`) |

## Requisitos

- JDK 17 o superior
- Maven 3.9 o superior
- Docker Desktop (o MySQL 8 local)
- Postman

## Inicio local

1. Inicia la base de datos: `docker compose up -d mysql`. El script `database/init.sql` crea `bd_usuario`, `bd_tecnico` y `bd_ticket`.
2. Desde la raíz compila los tres módulos: `mvn clean package`.
3. Abre tres terminales en la raíz y ejecuta una aplicación por terminal:

```
mvn -pl usuario-service spring-boot:run
mvn -pl tecnico-service spring-boot:run
mvn -pl ticket-service spring-boot:run
```

4. Importa `postman/Laboratorio-17-Soporte-tecnico.postman_collection.json` en Postman y ejecuta las carpetas **Flujo exitoso** (1 a 12, en orden) y **Casos de error** (13 a 21). Las variables `idUsuario`, `idTecnico` e `idTicket` se guardan automáticamente.

Credenciales locales por defecto: MySQL `root` / `root`. Cambia `DB_URL`, `DB_USER` y `DB_PASSWORD` para una instalación propia; con XAMPP (root sin contraseña) usa `DB_PASSWORD=` vacío o `--spring.datasource.password=`. Comprobación de disponibilidad: `GET /api/usuarios`, `GET /api/tecnicos` y `GET /api/tickets`.

## Perfiles y variables

| Configuración | `dev` (predeterminado) | `prod` |
| --- | --- | --- |
| Puerto | 8081 / 8082 / 8083; configurable con `SERVER_PORT` | Igual, configurable con `SERVER_PORT` |
| JDBC y credenciales | Valores locales de conveniencia (`localhost:3306`, `root`/`root`), reemplazables con `DB_URL`, `DB_USER`, `DB_PASSWORD` | `DB_URL`, `DB_USER`, `DB_PASSWORD` **obligatorios** por entorno |
| JPA | `ddl-auto=update` (crea/ajusta tablas), `show-sql: true` | `ddl-auto=validate` (solo valida el esquema), `show-sql: false` |
| URL de servicios | `USUARIOS_URL=http://localhost:8081`, `TECNICOS_URL=http://localhost:8082` | `USUARIOS_URL` y `TECNICOS_URL` **obligatorios** |
| Errores | `server.error.include-message: always` en ambos perfiles para que el mensaje viaje en la respuesta | Igual |

**Qué cambia entre ambientes:** en `dev` el entorno se autoconfigura y Hibernate actualiza el esquema; en `prod` todo valor sensible llega por variables de entorno (si falta alguna, la aplicación no arranca), el esquema se valida con `validate` y debe crearse con el mecanismo de migraciones del despliegue. Se activa con `SPRING_PROFILES_ACTIVE=prod`.

## API REST

| Servicio | Endpoints | Operaciones |
| --- | --- | --- |
| Usuario :8081 | `/api/usuarios` | GET listar, POST crear, GET/PUT/DELETE `/{id}` |
| Técnico :8082 | `/api/tecnicos` | GET listar, POST crear, GET/PUT/DELETE `/{id}` |
| Ticket :8083 | `/api/tickets` | GET listar, POST crear, GET/PUT/DELETE `/{id}`, PATCH `/{id}/estado`, GET `/usuario/{id}`, GET `/tecnico/{id}`, GET `/estado/{estado}` |

**Validaciones.** Usuario exige nombre y email con formato válido (email único). Técnico exige nombre, email único y especialidad. Ticket exige `idUsuario` e `idTecnico` positivos, asunto y descripción no vacíos y prioridad `BAJA`, `MEDIA` o `ALTA`; si no se envía estado, el ticket nace en `ABIERTO`. Al crear o actualizar un ticket se comprueba por REST que el usuario y el técnico existan.

**Regla de negocio de estado:** los estados son `ABIERTO`, `EN_PROCESO` y `CERRADO`; `CERRADO` es terminal y no admite más cambios.

**Respuestas principales:** `201` al crear, `200` al consultar/actualizar, `204` al eliminar, `400` para datos inválidos (validaciones, enum inválido o parámetro con tipo incorrecto), `404` para IDs inexistentes, `409` para email duplicado o ticket cerrado y `503` si `usuario-service` o `tecnico-service` no responden. Todas las respuestas de error siguen el mismo cuerpo: `timestamp`, `status`, `error`, `message` y `path` (y `errors` con el detalle por campo cuando falla Bean Validation).

## Evidencia de aceptación

Prueba pedida: **registrar un ticket, cambiar su estado y demostrar respuestas de error.**

- Flujo exitoso: paso 8 crea el ticket (`201`, nace `ABIERTO`), paso 10 lo pasa a `EN_PROCESO` (`200`) y paso 11 lo cierra (`200`).
- Casos de error: paso 13 prioridad `URGENTE` (`400`), paso 14 asunto vacío (`400` con detalle por campo), paso 15 usuario inexistente (`404`), paso 16 ticket inexistente (`404`), paso 17 estado inválido (`400`), paso 18 modificar un ticket cerrado (`409`), paso 19 usuario inexistente en PUT (`404`), paso 20 email duplicado (`409`).

Cada request principal incluye aserciones de código HTTP y guarda los IDs para encadenar llamadas. Para la evidencia visual, importa la colección, ejecútala con los tres servicios activos y captura el panel de Test Results de Postman (al menos un caso exitoso y un caso de error).

La ejecución completa de las 14 verificaciones (6 exitosas + 8 de error) con sus respuestas HTTP quedó registrada en `evidencias/pruebas-aceptacion.txt`, incluida la comprobación de que cada servicio creó su tabla en su propia base.

## Conclusiones

1. Separar usuarios, técnicos y tickets permite que cada servicio tenga responsabilidad única y pueda escalar o desplegarse de forma independiente, con un puerto propio.

2. Cada servicio persiste en su propia base (`bd_usuario`, `bd_tecnico`, `bd_ticket`), lo que reduce el acoplamiento: el ticket conserva solo identificadores y consulta a los propietarios de los datos por REST.

3. Spring Data JPA concentra el CRUD en los repositorios, y los enums `Prioridad` y `EstadoTicket` trasladan las reglas del dominio al modelo, evitando cadenas no verificadas en la base.

4. Los DTO con Bean Validation y el `@RestControllerAdvice` impiden que datos inválidos lleguen a la persistencia y garantizan respuestas HTTP consistentes: `400` con detalle por campo, `404` inexistente, `409` de conflicto y `503` si un servicio dependiente no responde.

5. Los perfiles `dev`/`prod` en `application.yml` dejan explícito qué valores cambian entre ambientes: en desarrollo los defaults bastan, en producción las variables de entorno son obligatorias y el esquema se valida en lugar de modificarse.

## Guion breve para sustentación

**¿Por qué separó el sistema en estos servicios?** Porque registrar usuarios, atender técnicos y gestionar tickets son responsabilidades distintas con ciclos de vida independientes; cada servicio se despliega por separado (8081, 8082, 8083) y puede escalar sin tocar a los demás.

**¿Cómo persiste los datos?** Cada servicio usa Spring Data JPA con su propio DataSource hacia MySQL: `usuario-service` → `bd_usuario`, `tecnico-service` → `bd_tecnico` y `ticket-service` → `bd_ticket`. No hay claves foráneas entre bases; el ticket guarda `idUsuario` e `idTecnico` y valida su existencia contra los servicios propietarios con `RestClient`.

**¿Qué ocurre cuando la API recibe información inválida?** Jakarta Bean Validation falla antes de llegar a JPA y el `GlobalExceptionHandler` responde `400 Bad Request` con `message` y `errors` por campo; un enum fuera de catálogo también da `400`. Si el ID no existe responde `404`, si el email está duplicado o el ticket está `CERRADO` responde `409`, y si un servicio dependiente no está disponible responde `503`. Nunca se inserta información inválida en la base.
