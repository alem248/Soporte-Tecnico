package pe.edu.laboratorio.ticket.dto;

/**
 * Resultado de consultar un recurso que pertenece a otro microservicio.
 * Permite que cada operación decida qué hacer: la consulta de detalle responde con datos
 * parciales, mientras que crear/actualizar rechaza la operación (404 o 503).
 */
public record ConsultaRemota<T>(Resultado resultado, T datos, String mensaje) {

    public enum Resultado { ENCONTRADO, NO_ENCONTRADO, SERVICIO_NO_DISPONIBLE }

    public static <T> ConsultaRemota<T> encontrado(T datos) {
        return new ConsultaRemota<>(Resultado.ENCONTRADO, datos, null);
    }

    public static <T> ConsultaRemota<T> noEncontrado(String mensaje) {
        return new ConsultaRemota<>(Resultado.NO_ENCONTRADO, null, mensaje);
    }

    /** Respuesta del fallback: datos de reemplazo y el motivo de la degradación. */
    public static <T> ConsultaRemota<T> noDisponible(T datosAlternativos, String mensaje) {
        return new ConsultaRemota<>(Resultado.SERVICIO_NO_DISPONIBLE, datosAlternativos, mensaje);
    }

    public boolean encontrado() { return resultado == Resultado.ENCONTRADO; }
}
