package pe.edu.laboratorio.ticket.dto;

import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Prioridad;
import pe.edu.laboratorio.ticket.model.Ticket;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista compuesta del ticket: datos propios + usuario y técnico consultados vía OpenFeign.
 * "advertencias" explica cualquier dato remoto que no se pudo obtener.
 */
public record TicketDetalleDTO(
        Long id,
        String asunto,
        String descripcion,
        Prioridad prioridad,
        EstadoTicket estado,
        LocalDateTime fechaRegistro,
        UsuarioDTO usuario,
        TecnicoDTO tecnico,
        boolean respuestaCompleta,
        List<String> advertencias) {

    public static TicketDetalleDTO de(Ticket t, ConsultaRemota<UsuarioDTO> usuario, ConsultaRemota<TecnicoDTO> tecnico) {
        List<String> advertencias = new ArrayList<>();
        if (!usuario.encontrado()) advertencias.add(usuario.mensaje());
        if (!tecnico.encontrado()) advertencias.add(tecnico.mensaje());
        return new TicketDetalleDTO(t.getId(), t.getAsunto(), t.getDescripcion(), t.getPrioridad(), t.getEstado(),
                t.getFechaRegistro(), usuario.datos(), tecnico.datos(), advertencias.isEmpty(), advertencias);
    }
}
