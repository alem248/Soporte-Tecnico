package pe.edu.laboratorio.ticket.service;

import pe.edu.laboratorio.ticket.dto.CambioEstadoRequest;
import pe.edu.laboratorio.ticket.dto.ConsultaRemota;
import pe.edu.laboratorio.ticket.dto.TicketDetalleDTO;
import pe.edu.laboratorio.ticket.dto.TicketRequest;
import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Ticket;
import pe.edu.laboratorio.ticket.repository.TicketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Reglas de negocio de los tickets. La existencia del usuario y del técnico se verifica
 * en sus microservicios propietarios a través de ClienteExternoService (OpenFeign + Eureka).
 */
@Service
public class TicketService {
    private final TicketRepository repository;
    private final ClienteExternoService clienteExterno;

    public TicketService(TicketRepository repository, ClienteExternoService clienteExterno) {
        this.repository = repository;
        this.clienteExterno = clienteExterno;
    }

    public List<Ticket> listar() { return repository.findAll(); }

    public Ticket obtener(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado con id " + id));
    }

    public List<Ticket> listarPorUsuario(Long idUsuario) { return repository.findByIdUsuario(idUsuario); }

    public List<Ticket> listarPorTecnico(Long idTecnico) { return repository.findByIdTecnico(idTecnico); }

    public List<Ticket> listarPorEstado(EstadoTicket estado) { return repository.findByEstado(estado); }

    /** Flujo inter-servicio: devuelve el ticket con los datos del usuario y del técnico. */
    public TicketDetalleDTO obtenerDetalle(Long id) {
        Ticket ticket = obtener(id);
        return TicketDetalleDTO.de(ticket,
                clienteExterno.consultarUsuario(ticket.getIdUsuario()),
                clienteExterno.consultarTecnico(ticket.getIdTecnico()));
    }

    public Ticket crear(TicketRequest r) {
        exigirExistencia(clienteExterno.consultarUsuario(r.idUsuario()));
        exigirExistencia(clienteExterno.consultarTecnico(r.idTecnico()));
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
        exigirExistencia(clienteExterno.consultarUsuario(r.idUsuario()));
        exigirExistencia(clienteExterno.consultarTecnico(r.idTecnico()));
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

    /**
     * Un ticket solo puede referenciar usuarios y técnicos confirmados por su microservicio.
     * Si el fallback indica que el servicio no está disponible, no se guardan referencias sin
     * validar: se responde 503 controlado (la consulta de detalle, en cambio, sí degrada).
     */
    private void exigirExistencia(ConsultaRemota<?> consulta) {
        switch (consulta.resultado()) {
            case NO_ENCONTRADO -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, consulta.mensaje());
            case SERVICIO_NO_DISPONIBLE -> throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    consulta.mensaje() + ". No se puede validar la referencia; intente nuevamente en unos segundos");
            case ENCONTRADO -> { }
        }
    }
}
