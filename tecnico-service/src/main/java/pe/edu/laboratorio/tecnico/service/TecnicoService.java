package pe.edu.laboratorio.tecnico.service;

import pe.edu.laboratorio.tecnico.dto.TecnicoRequest;
import pe.edu.laboratorio.tecnico.model.Tecnico;
import pe.edu.laboratorio.tecnico.repository.TecnicoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TecnicoService {
    private final TecnicoRepository repository;
    public TecnicoService(TecnicoRepository repository) { this.repository = repository; }

    public List<Tecnico> listar() { return repository.findAll(); }

    public Tecnico obtener(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado con id " + id));
    }

    public Tecnico crear(TecnicoRequest r) {
        validarEmailUnico(r.email(), null);
        return repository.save(new Tecnico(r.nombre().trim(), r.email().trim().toLowerCase(), r.especialidad().trim()));
    }

    public Tecnico actualizar(Long id, TecnicoRequest r) {
        Tecnico tecnico = obtener(id);
        validarEmailUnico(r.email(), id);
        tecnico.setNombre(r.nombre().trim());
        tecnico.setEmail(r.email().trim().toLowerCase());
        tecnico.setEspecialidad(r.especialidad().trim());
        return repository.save(tecnico);
    }

    public void eliminar(Long id) {
        if (!repository.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado con id " + id);
        repository.deleteById(id);
    }

    private void validarEmailUnico(String email, Long idActual) {
        boolean duplicado = repository.findByEmailIgnoreCase(email)
                .map(existente -> idActual == null || !existente.getId().equals(idActual))
                .orElse(false);
        if (duplicado) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un técnico con ese correo");
    }
}
