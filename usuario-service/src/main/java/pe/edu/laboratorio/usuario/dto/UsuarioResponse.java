package pe.edu.laboratorio.usuario.dto;

import pe.edu.laboratorio.usuario.model.Usuario;

/** Respuesta pública de un usuario: desacopla el contrato REST de la entidad JPA. */
public record UsuarioResponse(Long id, String nombre, String email, String telefono) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getTelefono());
    }
}
