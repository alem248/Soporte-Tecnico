package pe.edu.laboratorio.ticket.service;

import pe.edu.laboratorio.ticket.dto.CambioEstadoRequest;
import pe.edu.laboratorio.ticket.dto.TicketRequest;
import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Ticket;
import pe.edu.laboratorio.ticket.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TicketService {
    private final TicketRepository repository;
    private final RestClient client;
    @Value("${servicios.usuarios-url}") private String usuariosUrl;
    @Value("${servicios.tecnicos-url}") private String tecnicosUrl;

    public TicketService(TicketRepository repository, RestClient client) {
        this.repository = repository;
        this.client = client;
    }

    public List<Ticket> listar() { return repository.findAll(); }

    public Ticket obtener(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado con id " + id));
    }

    public List<Ticket> listarPorUsuario(Long idUsuario) { return repository.findByIdUsuario(idUsuario); }

    public List<Ticket> listarPorTecnico(Long idTecnico) { return repository.findByIdTecnico(idTecnico); }

    public List<Ticket> listarPorEstado(EstadoTicket estado) { return repository.findByEstado(estado); }


    public Ticket crear(TicketRequest r) {
        consultarUsuario(r.idUsuario());
        consultarTecnico(r.idTecnico());
        EstadoTicket estadoInicial = r.estado() == null ? EstadoTicket.ABIERTO : r.estado();
        return repository.save(new Ticket(
                r.idUsuario(),
                r.idTecnico(),
                r.asunto().trim(),
                r.descripcion().trim(),
                r.prioridad(),
                estadoInicial));
    }


    public Ticket actualizar(Long id, TicketRequest r) {
        Ticket ticket = obtener(id);
        validarTicketEditable(ticket);
        consultarUsuario(r.idUsuario());
        consultarTecnico(r.idTecnico());
        ticket.setIdUsuario(r.idUsuario());
        ticket.setIdTecnico(r.idTecnico());
        ticket.setAsunto(r.asunto().trim());
        ticket.setDescripcion(r.descripcion().trim());
        ticket.setPrioridad(r.prioridad());
        if (r.estado() != null) ticket.setEstado(r.estado());
        return repository.save(ticket);
    }


    public Ticket cambiarEstado(Long id, CambioEstadoRequest r) {
        Ticket ticket = obtener(id);
        validarTicketEditable(ticket);
        if (ticket.getEstado() == r.estado()) return ticket;
        ticket.setEstado(r.estado());
        return repository.save(ticket);
    }

    public void eliminar(Long id) {
        if (!repository.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado con id " + id);
        repository.deleteById(id);
    }

    private void validarTicketEditable(Ticket ticket) {
        if (ticket.getEstado() == EstadoTicket.CERRADO)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El ticket está CERRADO y ya no admite cambios");
    }

    private void consultarUsuario(Long id) {
        try { client.get().uri(usuariosUrl + "/api/usuarios/{id}", id).retrieve().toBodilessEntity(); }
        catch (HttpClientErrorException.NotFound ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado con id " + id); }
        catch (RestClientException ex) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comunicarse con usuario-service"); }
    }

    private void consultarTecnico(Long id) {
        try { client.get().uri(tecnicosUrl + "/api/tecnicos/{id}", id).retrieve().toBodilessEntity(); }
        catch (HttpClientErrorException.NotFound ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado con id " + id); }
        catch (RestClientException ex) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comunicarse con tecnico-service"); }
    }
}
