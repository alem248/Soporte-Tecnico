package pe.edu.laboratorio.ticket.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import pe.edu.laboratorio.ticket.dto.UsuarioDTO;

/**
 * Cliente declarativo OpenFeign hacia usuario-service.
 * Sin URL fija: "usuario-service" es el nombre registrado en Eureka y Spring Cloud
 * LoadBalancer elige la instancia en cada llamada.
 */
@FeignClient(name = "usuario-service", contextId = "usuarioClient")
public interface UsuarioClient {

    @GetMapping("/api/usuarios/{id}")
    UsuarioDTO obtener(@PathVariable("id") Long id);
}
