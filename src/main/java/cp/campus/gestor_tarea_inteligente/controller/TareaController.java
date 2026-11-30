package cp.campus.gestor_tarea_inteligente.controller;

import cp.campus.gestor_tarea_inteligente.dto.TareaRequest;
import cp.campus.gestor_tarea_inteligente.dto.TareaResponse;
import cp.campus.gestor_tarea_inteligente.service.TareaService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tareas")
public class TareaController {
    private final TareaService tareas;

    public TareaController(TareaService tareas) {
        this.tareas = tareas;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Tarea creada", useReturnTypeSchema = true)
    public ResponseEntity<TareaResponse> crear(@Valid @RequestBody TareaRequest request) {
        TareaResponse tarea = tareas.crear(request);
        return ResponseEntity.created(URI.create("/api/tareas/" + tarea.id())).body(tarea);
    }

    @GetMapping
    public List<TareaResponse> listar() {
        return tareas.listar();
    }

    @GetMapping("/recomendadas")
    public List<TareaResponse> recomendaciones() {
        return tareas.recomendaciones();
    }

    @GetMapping("/{id}")
    public TareaResponse consultar(@PathVariable Long id) {
        return tareas.consultar(id);
    }

    @PutMapping("/{id}")
    public TareaResponse actualizar(@PathVariable Long id, @Valid @RequestBody TareaRequest request) {
        return tareas.actualizar(id, request);
    }

    @PatchMapping("/{id}/finalizar")
    public TareaResponse finalizar(@PathVariable Long id) {
        return tareas.completar(id);
    }

    @PostMapping("/{id}/completar")
    public TareaResponse completar(@PathVariable Long id) {
        return tareas.completar(id);
    }
}
