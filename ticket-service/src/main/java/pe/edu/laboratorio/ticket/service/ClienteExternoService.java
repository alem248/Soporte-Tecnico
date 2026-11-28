package pe.edu.laboratorio.ticket.service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.edu.laboratorio.ticket.client.TecnicoClient;
import pe.edu.laboratorio.ticket.client.UsuarioClient;
import pe.edu.laboratorio.ticket.dto.ConsultaRemota;
import pe.edu.laboratorio.ticket.dto.TecnicoDTO;
import pe.edu.laboratorio.ticket.dto.UsuarioDTO;

/**
 * Comunicación con usuario-service y tecnico-service: OpenFeign + Circuit Breaker (Resilience4j).
 *
 * - Un 404 remoto se captura aquí: es un resultado de negocio y NO cuenta como fallo del circuito.
 * - Cualquier otra excepción (servicio caído, timeout, 5xx, sin instancias en Eureka) se registra
 *   como fallo; al superar el umbral el circuito se ABRE y las llamadas van directo al fallback
 *   sin esperar al servicio remoto (CallNotPermittedException).
 *
 * Los métodos viven en un bean propio (no dentro de TicketService) porque el aspecto
 * de Resilience4j solo actúa cuando la llamada atraviesa el proxy de Spring.
 */
@Service
public class ClienteExternoService {
    private static final Logger log = LoggerFactory.getLogger(ClienteExternoService.class);

    private final UsuarioClient usuarioClient;
    private final TecnicoClient tecnicoClient;

    public ClienteExternoService(UsuarioClient usuarioClient, TecnicoClient tecnicoClient) {
        this.usuarioClient = usuarioClient;
        this.tecnicoClient = tecnicoClient;
    }

    @CircuitBreaker(name = "usuarioService", fallbackMethod = "usuarioNoDisponible")
    public ConsultaRemota<UsuarioDTO> consultarUsuario(Long id) {
        try {
            return ConsultaRemota.encontrado(usuarioClient.obtener(id));
        } catch (FeignException.NotFound ex) {
            return ConsultaRemota.noEncontrado("Usuario no encontrado con id " + id);
        }
    }

    /** Fallback: respuesta controlada cuando usuario-service falla o el circuito está abierto. */
    public ConsultaRemota<UsuarioDTO> usuarioNoDisponible(Long id, Throwable causa) {
        log.warn("Fallback usuario-service (id={}): {}", id, causa.toString());
        return ConsultaRemota.noDisponible(UsuarioDTO.noDisponible(id), motivo("usuario-service", causa));
    }

    @CircuitBreaker(name = "tecnicoService", fallbackMethod = "tecnicoNoDisponible")
    public ConsultaRemota<TecnicoDTO> consultarTecnico(Long id) {
        try {
            return ConsultaRemota.encontrado(tecnicoClient.obtener(id));
        } catch (FeignException.NotFound ex) {
            return ConsultaRemota.noEncontrado("Técnico no encontrado con id " + id);
        }
    }

    /** Fallback: respuesta controlada cuando tecnico-service falla o el circuito está abierto. */
    public ConsultaRemota<TecnicoDTO> tecnicoNoDisponible(Long id, Throwable causa) {
        log.warn("Fallback tecnico-service (id={}): {}", id, causa.toString());
        return ConsultaRemota.noDisponible(TecnicoDTO.noDisponible(id), motivo("tecnico-service", causa));
    }

    private static String motivo(String servicio, Throwable causa) {
        return causa instanceof CallNotPermittedException
                ? servicio + " no disponible: circuit breaker ABIERTO, se omitió la llamada remota"
                : servicio + " no disponible: " + causa.getClass().getSimpleName();
    }
}
