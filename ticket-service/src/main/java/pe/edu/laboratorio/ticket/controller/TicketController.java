package pe.edu.laboratorio.ticket.controller;

import jakarta.validation.Valid;
import pe.edu.laboratorio.ticket.dto.CambioEstadoRequest;
import pe.edu.laboratorio.ticket.dto.TicketRequest;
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

    @GetMapping public List<Ticket> listar() { return service.listar(); }

    @GetMapping("/{id}") public Ticket obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @GetMapping("/usuario/{idUsuario}") public List<Ticket> listarPorUsuario(@PathVariable("idUsuario") Long idUsuario) { return service.listarPorUsuario(idUsuario); }

    @GetMapping("/tecnico/{idTecnico}") public List<Ticket> listarPorTecnico(@PathVariable("idTecnico") Long idTecnico) { return service.listarPorTecnico(idTecnico); }

    @GetMapping("/estado/{estado}") public List<Ticket> listarPorEstado(@PathVariable("estado") EstadoTicket estado) { return service.listarPorEstado(estado); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Ticket crear(@Valid @RequestBody TicketRequest request) { return service.crear(request); }

    @PutMapping("/{id}")
    public Ticket actualizar(@PathVariable("id") Long id, @Valid @RequestBody TicketRequest request) { return service.actualizar(id, request); }

    @PatchMapping("/{id}/estado")
    public Ticket cambiarEstado(@PathVariable("id") Long id, @Valid @RequestBody CambioEstadoRequest request) { return service.cambiarEstado(id, request); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) { service.eliminar(id); }
}
