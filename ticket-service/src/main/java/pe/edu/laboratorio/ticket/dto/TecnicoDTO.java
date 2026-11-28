package pe.edu.laboratorio.ticket.dto;

/** Copia local del contrato de tecnico-service (GET /api/tecnicos/{id}). */
public record TecnicoDTO(Long id, String nombre, String email, String especialidad) {

    /** Datos de reemplazo que entrega el fallback cuando tecnico-service no responde. */
    public static TecnicoDTO noDisponible(Long id) {
        return new TecnicoDTO(id, "No disponible", null, "No disponible");
    }
}
