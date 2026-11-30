package cp.campus.gestor_tarea_inteligente.controller;

import cp.campus.gestor_tarea_inteligente.dto.RecordatorioRequest;
import cp.campus.gestor_tarea_inteligente.dto.RecordatorioResponse;
import cp.campus.gestor_tarea_inteligente.service.RecordatorioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recordatorios")
@RequiredArgsConstructor
public class RecordatorioController {
    private final RecordatorioService recordatorioService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecordatorioResponse crear(@Valid @RequestBody RecordatorioRequest request) {
        return recordatorioService.crear(request);
    }

    @GetMapping
    public List<RecordatorioResponse> listar() {
        return recordatorioService.listar();
    }
}
