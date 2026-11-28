package pe.edu.laboratorio.ticket.exception;

import feign.FeignException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte las validaciones y los recursos inexistentes en respuestas HTTP con cuerpo predecible.
 * 400: datos inválidos (Bean Validation, JSON mal formado, parámetros con tipo incorrecto).
 * 404 / 409 / 503: lanzados por la capa de servicio con ResponseStatusException.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> manejarRespuestaDeEstado(ResponseStatusException ex, HttpServletRequest request) {
        int status = ex.getStatusCode().value();
        return ResponseEntity.status(status).body(cuerpo(status, mensajeDe(status, ex.getReason()), request));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(f -> campos.put(f.getField(), f.getDefaultMessage()));
        Map<String, Object> body = cuerpo(400, "La información enviada no cumple las validaciones", request);
        body.put("errors", campos);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> manejarCuerpoIlegible(HttpMessageNotReadableException ex, HttpServletRequest request) {
        String detalle = ex.getMostSpecificCause().getMessage();
        Map<String, Object> body = cuerpo(400, "Cuerpo de la petición inválido: verifique prioridad (BAJA|MEDIA|ALTA) y estado (ABIERTO|EN_PROCESO|CERRADO)", request);
        body.put("detail", detalle);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> manejarParametroIncorrecto(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String detalle = "El parámetro '" + ex.getName() + "' con valor '" + ex.getValue() + "' no es válido";
        Map<String, Object> body = cuerpo(400, "Parámetro inválido", request);
        body.put("detail", detalle);
        return ResponseEntity.badRequest().body(body);
    }

    /** Falla de comunicación con otro microservicio (caído, sin instancias en Eureka, error 5xx). */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> manejarFallaRemota(FeignException ex, HttpServletRequest request) {
        Map<String, Object> body = cuerpo(503, "Un microservicio dependiente no está disponible; intente nuevamente en unos segundos", request);
        body.put("detail", ex.getClass().getSimpleName() + " (HTTP " + ex.status() + ")");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    private Map<String, Object> cuerpo(int status, String message, HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status);
        body.put("error", HttpStatus.valueOf(status).getReasonPhrase());
        body.put("message", message);
        body.put("path", request.getRequestURI());
        return body;
    }

    private String mensajeDe(int status, String razon) {
        if (razon != null && !razon.isBlank()) return razon;
        return HttpStatus.valueOf(status).getReasonPhrase();
    }
}
