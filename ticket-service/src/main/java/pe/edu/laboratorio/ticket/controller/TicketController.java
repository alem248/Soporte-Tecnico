package pe.edu.laboratorio.ticket.controller;

import jakarta.validation.Valid;
import pe.edu.laboratorio.ticket.dto.CambioEstadoRequest;
import pe.edu.laboratorio.ticket.dto.TicketDetalleDTO;
import pe.edu.laboratorio.ticket.dto.TicketRequest;
import pe.edu.laboratorio.ticket.dto.TicketResponse;
import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Ticket;
import pe.edu.laboratorio.ticket.service.TicketService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService service;
    public TicketController(TicketService service) { this.service = service; }

    @GetMapping public List<TicketResponse> listar() { return aRespuesta(service.listar()); }

    @GetMapping("/{id}") public TicketResponse obtener(@PathVariable("id") Long id) { return TicketResponse.de(service.obtener(id)); }

    /** Operación inter-servicio: ticket + usuario (usuario-service) + técnico (tecnico-service) vía OpenFeign. */
    @GetMapping("/{id}/detalle") public TicketDetalleDTO detalle(@PathVariable("id") Long id) { return service.obtenerDetalle(id); }

    @GetMapping("/usuario/{idUsuario}")
    public List<TicketResponse> listarPorUsuario(@PathVariable("idUsuario") Long idUsuario) { return aRespuesta(service.listarPorUsuario(idUsuario)); }

    @GetMapping("/tecnico/{idTecnico}")
    public List<TicketResponse> listarPorTecnico(@PathVariable("idTecnico") Long idTecnico) { return aRespuesta(service.listarPorTecnico(idTecnico)); }

    @GetMapping("/estado/{estado}")
    public List<TicketResponse> listarPorEstado(@PathVariable("estado") EstadoTicket estado) { return aRespuesta(service.listarPorEstado(estado)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse crear(@Valid @RequestBody TicketRequest request) { return TicketResponse.de(service.crear(request)); }

    @PutMapping("/{id}")
    public TicketResponse actualizar(@PathVariable("id") Long id, @Valid @RequestBody TicketRequest request) {
        return TicketResponse.de(service.actualizar(id, request));
    }

    @PatchMapping("/{id}/estado")
    public TicketResponse cambiarEstado(@PathVariable("id") Long id, @Valid @RequestBody CambioEstadoRequest request) {
        return TicketResponse.de(service.cambiarEstado(id, request));
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) { service.eliminar(id); }

    private static List<TicketResponse> aRespuesta(List<Ticket> tickets) { return tickets.stream().map(TicketResponse::de).toList(); }
}
