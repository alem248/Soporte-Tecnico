package pe.edu.laboratorio.ticket.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import pe.edu.laboratorio.ticket.dto.TecnicoDTO;

/**
 * Cliente declarativo OpenFeign hacia tecnico-service.
 * Sin URL fija: "tecnico-service" es el nombre registrado en Eureka y Spring Cloud
 * LoadBalancer elige la instancia en cada llamada.
 */
@FeignClient(name = "tecnico-service", contextId = "tecnicoClient")
public interface TecnicoClient {

    @GetMapping("/api/tecnicos/{id}")
    TecnicoDTO obtener(@PathVariable("id") Long id);
}
