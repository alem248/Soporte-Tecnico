package pe.edu.laboratorio.usuario.controller;

import jakarta.validation.Valid;
import pe.edu.laboratorio.usuario.dto.UsuarioRequest;
import pe.edu.laboratorio.usuario.model.Usuario;
import pe.edu.laboratorio.usuario.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService service;
    public UsuarioController(UsuarioService service) { this.service = service; }

    @GetMapping public List<Usuario> listar() { return service.listar(); }

    @GetMapping("/{id}") public Usuario obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Usuario crear(@Valid @RequestBody UsuarioRequest request) { return service.crear(request); }

    @PutMapping("/{id}")
    public Usuario actualizar(@PathVariable("id") Long id, @Valid @RequestBody UsuarioRequest request) { return service.actualizar(id, request); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) { service.eliminar(id); }
}
