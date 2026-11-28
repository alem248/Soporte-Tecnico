package pe.edu.laboratorio.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import pe.edu.laboratorio.ticket.model.EstadoTicket;
import pe.edu.laboratorio.ticket.model.Prioridad;

/**
 * Petición de creación/actualización de un ticket.
 * El estado es opcional al crear: si no se envía, el ticket nace en ABIERTO.
 */
public record TicketRequest(
        @NotNull(message = "idUsuario es obligatorio") @Positive(message = "idUsuario debe ser un id positivo") Long idUsuario,
        @NotNull(message = "idTecnico es obligatorio") @Positive(message = "idTecnico debe ser un id positivo") Long idTecnico,
        @NotBlank(message = "el asunto es obligatorio") @Size(max = 150, message = "el asunto no puede superar 150 caracteres") String asunto,
        @NotBlank(message = "la descripción es obligatoria") @Size(max = 2000, message = "la descripción no puede superar 2000 caracteres") String descripcion,
        @NotNull(message = "la prioridad es obligatoria (BAJA, MEDIA o ALTA)") Prioridad prioridad,
        EstadoTicket estado) {}
