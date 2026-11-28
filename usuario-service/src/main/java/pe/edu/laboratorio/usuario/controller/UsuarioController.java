package pe.edu.laboratorio.usuario.controller;

import jakarta.validation.Valid;
import pe.edu.laboratorio.usuario.dto.UsuarioRequest;
import pe.edu.laboratorio.usuario.dto.UsuarioResponse;
import pe.edu.laboratorio.usuario.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService service;
    public UsuarioController(UsuarioService service) { this.service = service; }

    @GetMapping public List<UsuarioResponse> listar() { return service.listar().stream().map(UsuarioResponse::de).toList(); }

    @GetMapping("/{id}") public UsuarioResponse obtener(@PathVariable("id") Long id) { return UsuarioResponse.de(service.obtener(id)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) { return UsuarioResponse.de(service.crear(request)); }

    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable("id") Long id, @Valid @RequestBody UsuarioRequest request) {
        return UsuarioResponse.de(service.actualizar(id, request));
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) { service.eliminar(id); }
}
