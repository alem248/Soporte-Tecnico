package pe.edu.laboratorio.ticket.dto;

import jakarta.validation.constraints.NotNull;
import pe.edu.laboratorio.ticket.model.EstadoTicket;

/** Cuerpo de la operación PATCH /api/tickets/{id}/estado. */
public record CambioEstadoRequest(
        @NotNull(message = "el estado es obligatorio (ABIERTO, EN_PROCESO o CERRADO)") EstadoTicket estado) {}
