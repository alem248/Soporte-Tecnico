package pe.edu.laboratorio.ticket.dto;

/** Copia local del contrato de tecnico-service (GET /api/tecnicos/{id}). */
public record TecnicoDTO(Long id, String nombre, String email, String especialidad) {}
