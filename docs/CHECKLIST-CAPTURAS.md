# Checklist de capturas de pantalla (evidencias)

Guarda cada captura en `evidencias/` con el nombre sugerido. Antes de empezar: MySQL con los
scripts de `database/` cargados, y los 5 módulos arrancados en el orden del README
(eureka-server → microservicios → api-gateway). Todas las pruebas de API se hacen contra
**http://localhost:8080** (gateway) o la URL pública del gateway en la nube.

## A. Microservicios y bases de datos

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| A1 | Estructura del proyecto en el IDE | Los 5 módulos: `usuario-service`, `tecnico-service`, `ticket-service`, `eureka-server`, `api-gateway` | `A1-estructura.png` |
| A2 | Las 3 bases en MySQL (Workbench / phpMyAdmin / consola) | `bd_usuario.usuarios`, `bd_tecnico.tecnicos`, `bd_ticket.tickets` con los datos semilla | `A2-bases-datos.png` |
| A3 | `application.yml` de un microservicio | Perfiles `dev` y `prod` y variables `DB_URL`, `DB_USER`, `DB_PASSWORD`, `EUREKA_URL` | `A3-perfiles.png` |
| A4 | Consola de arranque de un microservicio | `The following 1 profile is active: "dev"` (o `"prod"`) y el puerto | `A4-arranque-perfil.png` |

## B. Eureka

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| B1 | Panel http://localhost:8761 | **USUARIO-SERVICE, TECNICO-SERVICE, TICKET-SERVICE y API-GATEWAY en estado UP** | `B1-eureka-panel.png` |
| B2 | Postman, carpeta *00 Eureka*, request *Servicios registrados* | Tests en verde (los 4 nombres registrados y `UP`) | `B2-eureka-postman.png` |

## C. API Gateway

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| C1 | `GET http://localhost:8080/actuator/gateway/routes` | Las 3 rutas con `uri: lb://usuario-service`, `lb://tecnico-service`, `lb://ticket-service` | `C1-gateway-rutas.png` |
| C2 | Postman Runner, carpetas *01 a 03* | CRUD completo por el **puerto 8080**: 201 al crear, 200 al listar/obtener/actualizar | `C2-crud-gateway.png` |
| C3 | Postman, carpeta *07 Limpieza* | `DELETE` con `204 No Content` y el GET posterior con `404` | `C3-delete-204.png` |

## D. OpenFeign (comunicación entre servicios)

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| D1 | `GET /api/tickets/{id}/detalle` (Postman, carpeta *04*) | `200`, `"respuestaCompleta": true` y los objetos `usuario` y `tecnico` con datos reales | `D1-feign-detalle.png` |
| D2 | `POST /api/tickets` con `idUsuario` inexistente | `404` *Usuario no encontrado con id 999999* (validado vía Feign) | `D2-feign-404.png` |
| D3 | Código de `UsuarioClient` / `TecnicoClient` | `@FeignClient(name = "usuario-service")`, sin URL fija | `D3-feign-codigo.png` |

## E. Resilience4j (circuit breaker y fallback)

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| E1 | `GET http://localhost:8083/actuator/circuitbreakers` (flujo normal) | `usuarioService` y `tecnicoService` en `CLOSED` | `E1-cb-closed.png` |
| E2 | Detener `usuario-service` (Ctrl+C o `docker compose stop usuario-service`) | Consola o Docker mostrando el servicio detenido | `E2-servicio-detenido.png` |
| E3 | `GET /api/tickets/1/detalle` con el servicio caído (carpeta *06*) | **`200`**, `"respuestaCompleta": false`, `usuario.nombre = "No disponible"` y la advertencia | `E3-fallback-detalle.png` |
| E4 | Repetir E3 4 o 5 veces y consultar `/actuator/circuitbreakers` | `usuarioService` en **`OPEN`** y la advertencia *circuit breaker ABIERTO* | `E4-cb-open.png` |
| E5 | `POST /api/tickets` con el servicio caído | `503` controlado (*No se puede validar la referencia...*) en vez de un error 500 | `E5-crear-503.png` |
| E6 | Log de `ticket-service` | Líneas `WARN ... Fallback usuario-service (id=1)` | `E6-log-fallback.png` |
| E7 | Volver a levantar `usuario-service`, esperar unos 15 s y repetir el detalle | `"respuestaCompleta": true` y el circuito vuelve a `CLOSED` | `E7-recuperacion.png` |

## F. Validaciones y errores

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| F1 | Usuario con email inválido / nombre vacío | `400` con `errors` por campo | `F1-400-validacion.png` |
| F2 | Ticket con prioridad `URGENTE` | `400` *Cuerpo de la petición inválido...* | `F2-400-enum.png` |
| F3 | `GET` de un id inexistente | `404` con cuerpo `timestamp/status/error/message/path` | `F3-404.png` |
| F4 | Email duplicado | `409 Conflict` | `F4-409.png` |
| F5 | Resumen de Postman Runner de toda la colección | Total de tests pasados | `F5-runner-resumen.png` |

## G. Despliegue en la nube

| # | Captura | Qué debe verse | Archivo sugerido |
|---|---|---|---|
| G1 | Proyecto de Railway (canvas) | Los 3 MySQL, `eureka-server`, `api-gateway` y los 3 microservicios en estado *Active* | `G1-railway-canvas.png` |
| G2 | Variables de un microservicio en Railway | `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `EUREKA_URL`, `EUREKA_INSTANCE_HOSTNAME` (oculta las contraseñas) | `G2-railway-variables.png` |
| G3 | Panel de Eureka público | Los servicios registrados con hostnames `*.railway.internal` | `G3-eureka-nube.png` |
| G4 | Postman con la URL pública del gateway | CRUD y `/detalle` respondiendo desde la nube | `G4-postman-nube.png` |
