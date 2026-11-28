package pe.edu.laboratorio.usuario.service;

import pe.edu.laboratorio.usuario.dto.UsuarioRequest;
import pe.edu.laboratorio.usuario.model.Usuario;
import pe.edu.laboratorio.usuario.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UsuarioService {
    private final UsuarioRepository repository;
    public UsuarioService(UsuarioRepository repository) { this.repository = repository; }

    public List<Usuario> listar() { return repository.findAll(); }

    public Usuario obtener(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado con id " + id));
    }

    public Usuario crear(UsuarioRequest r) {
        validarEmailUnico(r.email(), null);
        return repository.save(new Usuario(r.nombre().trim(), r.email().trim().toLowerCase(), normalizarTelefono(r.telefono())));
    }

    public Usuario actualizar(Long id, UsuarioRequest r) {
        Usuario usuario = obtener(id);
        validarEmailUnico(r.email(), id);
        usuario.setNombre(r.nombre().trim());
        usuario.setEmail(r.email().trim().toLowerCase());
        usuario.setTelefono(normalizarTelefono(r.telefono()));
        return repository.save(usuario);
    }

    public void eliminar(Long id) {
        if (!repository.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado con id " + id);
        repository.deleteById(id);
    }

    private void validarEmailUnico(String email, Long idActual) {
        boolean duplicado = repository.findByEmailIgnoreCase(email)
                .map(existente -> idActual == null || !existente.getId().equals(idActual))
                .orElse(false);
        if (duplicado) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese correo");
    }

    private String normalizarTelefono(String telefono) { return telefono == null ? null : telefono.trim(); }
}
