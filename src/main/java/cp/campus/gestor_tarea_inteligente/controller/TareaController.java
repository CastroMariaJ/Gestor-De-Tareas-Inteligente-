package cp.campus.gestor_tarea_inteligente.controller;

import cp.campus.gestor_tarea_inteligente.dto.TareaRequest;
import cp.campus.gestor_tarea_inteligente.dto.TareaResponse;
import cp.campus.gestor_tarea_inteligente.service.TareaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tareas")
@RequiredArgsConstructor
public class TareaController {
    private final TareaService tareaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TareaResponse crear(@Valid @RequestBody TareaRequest request) {
        return tareaService.crear(request);
    }

    @GetMapping
    public List<TareaResponse> listar() {
        return tareaService.listar();
    }

    @GetMapping("/recomendadas")
    public List<TareaResponse> recomendaciones() {
        return tareaService.recomendaciones();
    }

    @GetMapping("/{id}")
    public TareaResponse consultar(@PathVariable Long id) {
        return tareaService.consultar(id);
    }

    @PostMapping("/{id}/completar")
    public TareaResponse completar(@PathVariable Long id) {
        return tareaService.completar(id);
    }
}
