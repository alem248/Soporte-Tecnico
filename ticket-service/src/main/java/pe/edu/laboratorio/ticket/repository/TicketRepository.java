package pe.edu.laboratorio.ticket.repository;

import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByIdUsuario(Long idUsuario);
    List<Ticket> findByIdTecnico(Long idTecnico);
    List<Ticket> findByEstado(EstadoTicket estado);
}
