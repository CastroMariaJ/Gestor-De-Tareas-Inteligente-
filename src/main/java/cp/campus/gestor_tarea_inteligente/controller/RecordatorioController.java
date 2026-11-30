package cp.campus.gestor_tarea_inteligente.controller;

import cp.campus.gestor_tarea_inteligente.dto.RecordatorioRequest;
import cp.campus.gestor_tarea_inteligente.dto.RecordatorioResponse;
import cp.campus.gestor_tarea_inteligente.service.RecordatorioService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/recordatorios")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class RecordatorioController {
    private final RecordatorioService recordatorioService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecordatorioResponse crear(@Valid @RequestBody RecordatorioRequest request, Principal principal) {
        return recordatorioService.crear(request, Long.valueOf(principal.getName()));
    }

    @GetMapping
    public List<RecordatorioResponse> listar(Principal principal) {
        return recordatorioService.listar(Long.valueOf(principal.getName()));
    }
}
