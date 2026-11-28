package pe.edu.laboratorio.ticket.dto;

/**
 * Resultado de consultar un recurso que pertenece a otro microservicio.
 * Permite que cada operación decida qué hacer (404, respuesta parcial, etc.).
 */
public record ConsultaRemota<T>(Resultado resultado, T datos, String mensaje) {

    public enum Resultado { ENCONTRADO, NO_ENCONTRADO }

    public static <T> ConsultaRemota<T> encontrado(T datos) {
        return new ConsultaRemota<>(Resultado.ENCONTRADO, datos, null);
    }

    public static <T> ConsultaRemota<T> noEncontrado(String mensaje) {
        return new ConsultaRemota<>(Resultado.NO_ENCONTRADO, null, mensaje);
    }

    public boolean encontrado() { return resultado == Resultado.ENCONTRADO; }
}
