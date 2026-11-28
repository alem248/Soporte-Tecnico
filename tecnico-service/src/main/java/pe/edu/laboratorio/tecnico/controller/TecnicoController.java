package pe.edu.laboratorio.tecnico.controller;

import jakarta.validation.Valid;
import pe.edu.laboratorio.tecnico.dto.TecnicoRequest;
import pe.edu.laboratorio.tecnico.model.Tecnico;
import pe.edu.laboratorio.tecnico.service.TecnicoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tecnicos")
public class TecnicoController {
    private final TecnicoService service;
    public TecnicoController(TecnicoService service) { this.service = service; }

    @GetMapping public List<Tecnico> listar() { return service.listar(); }

    @GetMapping("/{id}") public Tecnico obtener(@PathVariable("id") Long id) { return service.obtener(id); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Tecnico crear(@Valid @RequestBody TecnicoRequest request) { return service.crear(request); }

    @PutMapping("/{id}")
    public Tecnico actualizar(@PathVariable("id") Long id, @Valid @RequestBody TecnicoRequest request) { return service.actualizar(id, request); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) { service.eliminar(id); }
}
