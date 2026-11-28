package pe.edu.laboratorio.ticket.dto;

/** Copia local del contrato de usuario-service (GET /api/usuarios/{id}). */
public record UsuarioDTO(Long id, String nombre, String email, String telefono) {

    /** Datos de reemplazo que entrega el fallback cuando usuario-service no responde. */
    public static UsuarioDTO noDisponible(Long id) {
        return new UsuarioDTO(id, "No disponible", null, null);
    }
}
