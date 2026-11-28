package pe.edu.laboratorio.ticket.service;

import feign.FeignException;
import org.springframework.stereotype.Service;
import pe.edu.laboratorio.ticket.client.TecnicoClient;
import pe.edu.laboratorio.ticket.client.UsuarioClient;
import pe.edu.laboratorio.ticket.dto.ConsultaRemota;
import pe.edu.laboratorio.ticket.dto.TecnicoDTO;
import pe.edu.laboratorio.ticket.dto.UsuarioDTO;

/**
 * Comunicación con usuario-service y tecnico-service mediante OpenFeign.
 * Un 404 remoto es un resultado de negocio (el recurso no existe), no un fallo de comunicación.
 */
@Service
public class ClienteExternoService {

    private final UsuarioClient usuarioClient;
    private final TecnicoClient tecnicoClient;

    public ClienteExternoService(UsuarioClient usuarioClient, TecnicoClient tecnicoClient) {
        this.usuarioClient = usuarioClient;
        this.tecnicoClient = tecnicoClient;
    }

    public ConsultaRemota<UsuarioDTO> consultarUsuario(Long id) {
        try {
            return ConsultaRemota.encontrado(usuarioClient.obtener(id));
        } catch (FeignException.NotFound ex) {
            return ConsultaRemota.noEncontrado("Usuario no encontrado con id " + id);
        }
    }

    public ConsultaRemota<TecnicoDTO> consultarTecnico(Long id) {
        try {
            return ConsultaRemota.encontrado(tecnicoClient.obtener(id));
        } catch (FeignException.NotFound ex) {
            return ConsultaRemota.noEncontrado("Técnico no encontrado con id " + id);
        }
    }
}
