# Guía de evidencias – Laboratorio 17 (Etapa 2: Eureka, Gateway, OpenFeign, Resilience4j)

Estudiante: **Alexandra Ximena Quispe Mallqui – Sección A**

Todo se ejecuta desde la raíz del proyecto. Puertos:

| Proceso | Puerto | URL |
|---|---|---|
| eureka-server | 8761 | http://localhost:8761 |
| api-gateway | 8080 | http://localhost:8080 |
| usuario-service | 8081 | http://localhost:8081 |
| tecnico-service | 8082 | http://localhost:8082 |
| ticket-service | 8083 | http://localhost:8083 |

> En Postman usa la colección `postman/Evaluacion04-Microservicios.postman_collection.json`.
> Variables: `gatewayUrl = http://localhost:8080`, `eurekaUrl = http://localhost:8761`,
> `ticketServiceUrl = http://localhost:8083`.

---

## 0. Compilar y levantar todo (5 terminales)

```powershell
mvn -B clean package -DskipTests
```

```powershell
java -jar "eureka-server\target\eureka-server-1.0.0.jar"
```
```powershell
java -jar "usuario-service\target\usuario-service-1.0.0.jar" "--spring.datasource.password="
```
```powershell
java -jar "tecnico-service\target\tecnico-service-1.0.0.jar" "--spring.datasource.password="
```
```powershell
java -jar "ticket-service\target\ticket-service-1.0.0.jar" "--spring.datasource.password="
```
```powershell
java -jar "api-gateway\target\api-gateway-1.0.0.jar"
```

(Estas dos contraseñas vacías son solo para XAMPP local; en la nube se usa `DB_PASSWORD`.)

Detener todo:
```powershell
Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object { $_.CommandLine -like '*-jar*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
```

---

## 1. EVIDENCIA: panel Eureka con los servicios registrados

**Captura de pantalla** (la que pide la Parte B):

1. Abre en el navegador: **http://localhost:8761**
2. Espera ~30 s tras el arranque.
3. En *Eureka → DS Replicas → Instances currently registered with Eureka* deben aparecer
   **USUARIO-SERVICE, TECNICO-SERVICE, TICKET-SERVICE y API-GATEWAY**, todos en estado **UP**.
4. Captura completa de la tabla → `evidencias/B1-eureka-panel.png`

Comando alternativo (misma información en JSON, para pegar en Postman):

```
GET http://localhost:8761/eureka/apps
Headers:  Accept: application/json
```
Esperado `200`: JSON con `applications.application[]` conteniendo los 4 nombres y `"status": "UP"`.

---

## 2. EVIDENCIA: CRUD a través del API Gateway (Parte C)

Todas las llamadas van al **puerto 8080** (nunca a 8081/8082/8083). En Postman, carpeta *01 a 03*.

### 2.1 Crear usuario → 201

```
POST http://localhost:8080/api/usuarios
Content-Type: application/json
```
```json
{
  "nombre": "María Pérez",
  "email": "maria.perez.1@empresa.com",
  "telefono": "987654321"
}
```
Esperado `201 Created` → `{"id": 1, "nombre": "María Pérez", ...}`. **Guarda el `id`** (Postman lo guarda en la variable `idUsuario`).

### 2.2 Consultar / actualizar usuario

```
GET    http://localhost:8080/api/usuarios/{idUsuario}          → 200
PUT    http://localhost:8080/api/usuarios/{idUsuario}          → 200
```
PUT body:
```json
{
  "nombre": "María Pérez Rojas",
  "email": "maria.perez.1@empresa.com",
  "telefono": "987000111"
}
```

### 2.3 Crear técnico → 201

```
POST http://localhost:8080/api/tecnicos
Content-Type: application/json
```
```json
{
  "nombre": "Carlos Ramos",
  "email": "carlos.ramos.1@soporte.com",
  "especialidad": "Redes"
}
```

### 2.4 Crear ticket → 201

```
POST http://localhost:8080/api/tickets
Content-Type: application/json
```
```json
{
  "idUsuario": 1,
  "idTecnico": 1,
  "asunto": "PC no enciende",
  "descripcion": "La PC de recepción no enciende desde esta mañana.",
  "prioridad": "ALTA"
}
```
Esperado `201`, con `"estado": "ABIERTO"`.

### 2.5 Listar, obtener y cambiar estado

```
GET    http://localhost:8080/api/tickets                      → 200
GET    http://localhost:8080/api/tickets/{idTicket}            → 200
PUT    http://localhost:8080/api/tickets/{idTicket}            → 200   (mismo body que 2.4)
PATCH  http://localhost:8080/api/tickets/{idTicket}/estado     → 200
```
PATCH body:
```json
{ "estado": "EN_PROCESO" }
```
Filtros: `GET /api/tickets/estado/EN_PROCESO`, `GET /api/tickets/usuario/{id}`, `GET /api/tickets/tecnico/{id}`.

### 2.6 Errores manejados (captura de respuestas HTTP correctas)

```
GET   http://localhost:8080/api/tickets/999999        → 404
POST  http://localhost:8080/api/usuarios              → 400  (body abajo)
POST  http://localhost:8080/api/tickets               → 404  (idUsuario 999999, validado vía Feign)
```
```json
{ "nombre": "", "email": "no-es-un-email" }
```
```json
{ "idUsuario": 999999, "idTecnico": 1, "asunto": "Prueba", "descripcion": "Usuario inexistente", "prioridad": "BAJA" }
```

---

## 3. EVIDENCIA: comunicación entre microservicios con OpenFeign (Parte D)

**Captura**: `evidencias/D1-feign-detalle.png`

```
GET http://localhost:8080/api/tickets/{idTicket}/detalle
```
Esperado `200` con el ticket compuesto; `ticket-service` llama por OpenFeign
(`@FeignClient(name="usuario-service")` / `("tecnico-service")`, resueltos en Eureka) a los otros dos servicios:

```json
{
  "id": 1,
  "asunto": "PC no enciende",
  "descripcion": "La PC de recepción no enciende desde esta mañana.",
  "prioridad": "ALTA",
  "estado": "ABIERTO",
  "fechaRegistro": "2026-11-28T10:15:00",
  "usuario": { "id": 1, "nombre": "María Pérez Rojas", "email": "maria.perez.1@empresa.com", "telefono": "987000111" },
  "tecnico": { "id": 1, "nombre": "Carlos Ramos", "email": "carlos.ramos.1@soporte.com", "especialidad": "Redes" },
  "respuestaCompleta": true,
  "advertencias": []
}
```

Comprobación extra (validación remota vía Feign): crear un ticket con `idUsuario` inexistente → `404`
con mensaje *"Usuario no encontrado con id 999999"*.

---

## 4. EVIDENCIA: funcionamiento normal Y respuesta alternativa (Parte E)

### 4.1 ANTES de la caída (funcionamiento normal)

```
GET http://localhost:8083/actuator/circuitbreakers
```
Esperado `200`: `usuarioService` y `tecnicoService` en **`"state": "CLOSED"`**.
→ Captura `evidencias/E1-cb-closed.png`

Repite `GET http://localhost:8080/api/tickets/{id}/detalle` → `respuestaCompleta: true` con datos reales.
→ Captura `evidencias/D1-feign-detalle.png` (funcionamiento normal, sirve también para la Parte D).

### 4.2 Simular la caída de usuario-service

En la terminal donde corre usuario-service: **Ctrl+C** (o este comando):
```powershell
Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object { $_.CommandLine -like '*usuario-service*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
```
Espera ~10 s.
→ Captura de la terminal con el servicio detenido → `evidencias/E2-servicio-detenido.png`

### 4.3 Con el servicio caído: fallback (la operación NO se interrumpe)

```
GET http://localhost:8080/api/tickets/{id}/detalle
```
Repite **4 a 5 veces**. Las primeras tardan ~2 s (timeout) y luego el circuito se abre;
siempre responde `200`:

```json
{
  "id": 1,
  "asunto": "PC no enciende",
  "prioridad": "ALTA",
  "estado": "ABIERTO",
  "usuario": { "id": 1, "nombre": "No disponible", "email": null, "telefono": null },
  "tecnico": { "id": 1, "nombre": "Carlos Ramos", "email": "carlos.ramos.1@soporte.com", "especialidad": "Redes" },
  "respuestaCompleta": false,
  "advertencias": ["usuario-service no disponible: circuit breaker ABIERTO, se omitió la llamada remota"]
}
```
→ Captura `evidencias/E3-fallback-detalle.png`

### 4.4 Circuito abierto

```
GET http://localhost:8083/actuator/circuitbreakers
```
Esperado: `usuarioService` en **`"state": "OPEN"`** (y `tecnicoService` sigue en `CLOSED`).
→ Captura `evidencias/E4-cb-open.png`

Detalle de eventos (opcional):
```
GET http://localhost:8083/actuator/circuitbreakerevents/usuarioService
```

### 4.5 La operación de escritura no se rompe: 503 controlado

```
POST http://localhost:8080/api/tickets
Content-Type: application/json
```
```json
{
  "idUsuario": 1,
  "idTecnico": 1,
  "asunto": "Prueba con servicio caído",
  "descripcion": "No debe guardarse sin validar el usuario",
  "prioridad": "BAJA"
}
```
Esperado `503 Service Unavailable` con mensaje controlado
*"…No se puede validar la referencia; intente nuevamente en unos segundos"*
(en vez de un 500 sin explicación).
→ Captura `evidencias/E5-crear-503.png`

Log de la terminal de ticket-service (respaldo):
```
WARN ... Fallback usuario-service (id=1): ...
```
→ Captura `evidencias/E6-log-fallback.png`

### 4.6 Recuperación

Vuelve a arrancar usuario-service:
```powershell
java -jar "usuario-service\target\usuario-service-1.0.0.jar" "--spring.datasource.password="
```
Espera ~20 s y repite el `GET .../detalle` → otra vez `respuestaCompleta: true` con datos reales,
y `/actuator/circuitbreakers` vuelve a `CLOSED`.
→ Captura `evidencias/E7-recuperacion.png`

---

## 5. Resumen rápido de qué captura va en cada requisito

| Requisito de la consigna | Qué mostrar | Archivo |
|---|---|---|
| Panel Eureka con servicios registrados | Navegador en `localhost:8761` con los 4 servicios UP | `B1-eureka-panel.png` |
| Solicitudes Postman vía Gateway | Postman con URL `localhost:8080` y respuesta 201/200 | `C2-crud-gateway.png` |
| Comunicación entre dos microservicios | `GET /api/tickets/{id}/detalle` con `usuario` y `tecnico` reales | `D1-feign-detalle.png` |
| Circuit Breaker funcionando | `/actuator/circuitbreakers` en `CLOSED` y luego en `OPEN` | `E1-cb-closed.png`, `E4-cb-open.png` |
| Respuesta alternativa ante la caída | `detalle` con `usuario.nombre = "No disponible"` y `respuestaCompleta: false` | `E3-fallback-detalle.png` |
| Pruebas funcionales con Postman | Runner de la colección con todos los tests en verde | `F5-runner-resumen.png` |
