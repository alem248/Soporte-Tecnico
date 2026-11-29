$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$eureka = 'http://localhost:8761'
$gw     = 'http://localhost:8080'
$ticket = 'http://localhost:8083'
$marca  = Get-Date -Format 'HHmmss'
$global:ok = 0
$global:ko = 0

function Req($m, $url, $body, $headers) {
  try {
    $p = @{ Uri = $url; Method = $m; UseBasicParsing = $true }
    if ($body) { $p.Body = $body; $p.ContentType = 'application/json' }
    if ($headers) { $p.Headers = $headers }
    $r = Invoke-WebRequest @p
    $contenido = $r.Content
    if ($contenido -is [byte[]]) { $contenido = [System.Text.Encoding]::UTF8.GetString($contenido) }
    return @{ code = [int]$r.StatusCode; body = $contenido }
  } catch {
    $resp = $_.Exception.Response
    if ($resp) {
      $reader = New-Object System.IO.StreamReader($resp.GetResponseStream())
      return @{ code = [int]$resp.StatusCode; body = $reader.ReadToEnd() }
    }
    return @{ code = 0; body = $_.Exception.Message }
  }
}

function Check($nombre, $r, $esperado) {
  if ($r.code -eq $esperado) { $global:ok++; "  [OK]   $nombre -> $($r.code)" }
  else { $global:ko++; "  [FAIL] $nombre -> $($r.code) (esperado $esperado)`n         $($r.body)" }
}

function Detalle($id) { Req GET "$gw/api/tickets/$id/detalle" }

"==============================================================="
" ETAPA 2 - PRUEBAS DE ARQUITECTURA DE MICROSERVICIOS"
"==============================================================="

"  esperando a los cinco procesos y a las caches de Eureka..."
$puertos = 8761,8080,8081,8082,8083
$limite = (Get-Date).AddSeconds(120)
do {
  $abiertos = @($puertos | Where-Object { Test-NetConnection -ComputerName localhost -Port $_ -InformationLevel Quiet -WarningAction SilentlyContinue })
  if ($abiertos.Count -eq 5) { break }
  Start-Sleep -Seconds 5
} while ((Get-Date) -lt $limite)
"  puertos abiertos: $($abiertos.Count)/5"
Start-Sleep -Seconds 25

"`n--- PARTE B: Eureka Server (registro y descubrimiento) ---"
$apps = Req GET "$eureka/eureka/apps" $null @{ Accept = 'application/json' }
Check "GET /eureka/apps" $apps 200
$contenido = $apps.body.ToUpper()
foreach ($s in 'USUARIO-SERVICE','TECNICO-SERVICE','TICKET-SERVICE','API-GATEWAY') {
  if ($contenido -match $s) { $global:ok++; "  [OK]   $s registrado en Eureka" }
  else { $global:ko++; "  [FAIL] $s NO aparece en Eureka" }
}

"`n--- PARTE C: CRUD a traves del API Gateway (:8080) ---"
$u = Req POST "$gw/api/usuarios" ('{"nombre":"Ana Torres","email":"ana.torres.' + $marca + '@empresa.com","telefono":"988777666"}')
Check "POST /api/usuarios" $u 201
$idUsuario = ($u.body | ConvertFrom-Json).id

$g1 = Req GET "$gw/api/usuarios/$idUsuario"
Check "GET /api/usuarios/{id}" $g1 200

$u2 = Req PUT "$gw/api/usuarios/$idUsuario" ('{"nombre":"Ana Torres v2","email":"ana.torres.' + $marca + '@empresa.com","telefono":"988777666"}')
Check "PUT /api/usuarios/{id}" $u2 200

$t = Req POST "$gw/api/tecnicos" ('{"nombre":"Luis Vera","email":"luis.vera.' + $marca + '@empresa.com","especialidad":"Soporte"}')
Check "POST /api/tecnicos" $t 201
$idTecnico = ($t.body | ConvertFrom-Json).id

$tk = Req POST "$gw/api/tickets" ('{"idUsuario":' + $idUsuario + ',"idTecnico":' + $idTecnico + ',"asunto":"Fallo de red en recepcion","descripcion":"El switch del area de recepcion no entrega IP.","prioridad":"ALTA"}')
Check "POST /api/tickets" $tk 201
$idTicket = ($tk.body | ConvertFrom-Json).id

$lista = Req GET "$gw/api/tickets"
Check "GET /api/tickets" $lista 200

$e1 = Req PATCH "$gw/api/tickets/$idTicket/estado" '{"estado":"EN_PROCESO"}'
Check "PATCH /api/tickets/{id}/estado" $e1 200

"`n--- PARTE D: comunicacion entre microservicios con OpenFeign ---"
$d = Detalle $idTicket
Check "GET /api/tickets/{id}/detalle" $d 200
$dd = $d.body | ConvertFrom-Json
if ($dd.usuario.nombre -eq 'Ana Torres v2' -and $dd.tecnico.nombre -eq 'Luis Vera') {
  $global:ok++; "  [OK]   ticket compuesto con datos reales -> usuario='$($dd.usuario.nombre)', tecnico='$($dd.tecnico.nombre)'"
} else {
  $global:ko++; "  [FAIL] datos inesperados: $($d.body)"
}

$cb = Req GET "$ticket/actuator/circuitbreakers"
Check "GET /actuator/circuitbreakers (estado normal)" $cb 200
if ($cb.body -match 'usuarioService') { $global:ok++; "  [OK]   circuitos expuestos: $($cb.body)" }

"`n--- errores manejados a traves del Gateway ---"
$e404 = Req GET "$gw/api/tickets/999999"
Check "GET /api/tickets/999999 (404)" $e404 404
$e400 = Req POST "$gw/api/tickets" ('{"idUsuario":' + $idUsuario + ',"idTecnico":' + $idTecnico + ',"asunto":"","descripcion":"sin asunto","prioridad":"BAJA"}')
Check "POST /api/tickets sin asunto (400)" $e400 400

"`n--- PARTE E: caida de usuario-service y respuesta alternativa ---"
"  (deteniendo usuario-service...)"
Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object { $_.CommandLine -like '*usuario-service*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
Start-Sleep -Seconds 5

for ($i = 1; $i -le 5; $i++) {
  $x = Detalle $idTicket
  "  intento $i -> HTTP $($x.code): $(if ($x.body) { ($x.body | ConvertFrom-Json).usuario.nombre } else { 'sin cuerpo' })"
}
$dn = Detalle $idTicket
Check "GET detalle con usuario-service caido (sigue respondiendo 200)" $dn 200
$dnj = $dn.body | ConvertFrom-Json
if ($dnj.usuario.nombre -eq 'No disponible' -and $dnj.respuestaCompleta -eq $false) { $global:ok++; "  [OK]   fallback aplicado: usuario='$($dnj.usuario.nombre)', advertencias='$($dnj.advertencias -join ' | ')'" }
else { $global:ko++; "  [FAIL] no se aplico el fallback: $($dn.body)" }

$cb2 = Req GET "$ticket/actuator/circuitbreakers"
Check "GET /actuator/circuitbreakers (circuito abierto)" $cb2 200
if ($cb2.body -match '"state"\s*:\s*"OPEN"') { $global:ok++; "  [OK]   circuito OPEN: $($cb2.body)" }
else { $global:ko++; "  [FAIL] se esperaba state OPEN: $($cb2.body)" }

$tk2 = Req POST "$gw/api/tickets" ('{"idUsuario":' + $idUsuario + ',"idTecnico":' + $idTecnico + ',"asunto":"Ticket creado con circuito abierto","descripcion":"No se guarda la referencia sin validar.","prioridad":"BAJA"}')
Check "POST /api/tickets con servicio caido (503 controlado, no 500)" $tk2 503
if ($tk2.body -match 'No se puede validar la referencia') { $global:ok++; "  [OK]   503 controlado: $($tk2.body)" }

"`n--- recuperacion del servicio y cierre del circuito ---"
"  (reiniciando usuario-service...)"
Start-Process -FilePath "java" -ArgumentList '-jar','usuario-service\target\usuario-service-1.0.0.jar','--spring.datasource.password=' -WorkingDirectory (Get-Location) -WindowStyle Hidden
$limite = (Get-Date).AddSeconds(90)
$recuperado = $false
do {
  Start-Sleep -Seconds 6
  $x = Detalle $idTicket
  if ($x.code -eq 200) {
    $n = ($x.body | ConvertFrom-Json).usuario.nombre
    if ($n -ne 'No disponible') { $recuperado = $true; "  recuperado tras reinicio: usuario='$n' (HTTP $($x.code))" }
    else { "  circuito todavia OPEN/fallback -> '$n'" }
  } else { "  intento con HTTP $($x.code)" }
} while (-not $recuperado -and (Get-Date) -lt $limite)
if ($recuperado) { $global:ok++; "  [OK]   el circuito volvio a CLOSED con datos reales" }
else { $global:ko++; "  [FAIL] no se recupero en 90s" }

$cb3 = Req GET "$ticket/actuator/circuitbreakers"
"  estado final: $($cb3.body)"

"`n==============================================================="
" RESULTADO: $($global:ok) correctas / $($global:ko) incorrectas"
"==============================================================="
"ticket de prueba: $idTicket | usuario: $idUsuario | tecnico: $idTecnico"
