package pe.edu.laboratorio.tecnico.dto;

import pe.edu.laboratorio.tecnico.model.Tecnico;

/** Respuesta pública de un técnico: desacopla el contrato REST de la entidad JPA. */
public record TecnicoResponse(Long id, String nombre, String email, String especialidad) {

    public static TecnicoResponse de(Tecnico tecnico) {
        return new TecnicoResponse(tecnico.getId(), tecnico.getNombre(), tecnico.getEmail(), tecnico.getEspecialidad());
    }
}
