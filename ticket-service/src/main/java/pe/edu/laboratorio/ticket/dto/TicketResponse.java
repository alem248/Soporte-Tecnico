package pe.edu.laboratorio.ticket.dto;

import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Prioridad;
import pe.edu.laboratorio.ticket.model.Ticket;

import java.time.LocalDateTime;

/** Respuesta pública de un ticket: desacopla el contrato REST de la entidad JPA. */
public record TicketResponse(
        Long id,
        Long idUsuario,
        Long idTecnico,
        String asunto,
        String descripcion,
        Prioridad prioridad,
        EstadoTicket estado,
        LocalDateTime fechaRegistro) {

    public static TicketResponse de(Ticket t) {
        return new TicketResponse(t.getId(), t.getIdUsuario(), t.getIdTecnico(), t.getAsunto(),
                t.getDescripcion(), t.getPrioridad(), t.getEstado(), t.getFechaRegistro());
    }
}
