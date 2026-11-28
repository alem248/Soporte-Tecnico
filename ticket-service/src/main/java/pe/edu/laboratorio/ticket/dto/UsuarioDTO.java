package pe.edu.laboratorio.ticket.dto;

/** Copia local del contrato de usuario-service (GET /api/usuarios/{id}). */
public record UsuarioDTO(Long id, String nombre, String email, String telefono) {}
