package pe.edu.laboratorio.tecnico.controller;

import jakarta.validation.Valid;
import pe.edu.laboratorio.tecnico.dto.TecnicoRequest;
import pe.edu.laboratorio.tecnico.dto.TecnicoResponse;
import pe.edu.laboratorio.tecnico.service.TecnicoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tecnicos")
public class TecnicoController {
    private final TecnicoService service;
    public TecnicoController(TecnicoService service) { this.service = service; }

    @GetMapping public List<TecnicoResponse> listar() { return service.listar().stream().map(TecnicoResponse::de).toList(); }

    @GetMapping("/{id}") public TecnicoResponse obtener(@PathVariable("id") Long id) { return TecnicoResponse.de(service.obtener(id)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public TecnicoResponse crear(@Valid @RequestBody TecnicoRequest request) { return TecnicoResponse.de(service.crear(request)); }

    @PutMapping("/{id}")
    public TecnicoResponse actualizar(@PathVariable("id") Long id, @Valid @RequestBody TecnicoRequest request) {
        return TecnicoResponse.de(service.actualizar(id, request));
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) { service.eliminar(id); }
}
