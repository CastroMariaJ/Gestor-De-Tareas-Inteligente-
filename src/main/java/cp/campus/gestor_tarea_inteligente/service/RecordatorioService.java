package cp.campus.gestor_tarea_inteligente.service;

import cp.campus.gestor_tarea_inteligente.dto.RecordatorioRequest;
import cp.campus.gestor_tarea_inteligente.dto.RecordatorioResponse;
import cp.campus.gestor_tarea_inteligente.entity.Recordatorio;
import cp.campus.gestor_tarea_inteligente.entity.Tarea;
import cp.campus.gestor_tarea_inteligente.repository.RecordatorioRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RecordatorioService {
    private final RecordatorioRepository recordatorioRepository;
    private final TareaService tareaService;

    public RecordatorioResponse crear(RecordatorioRequest request) {
        Tarea tarea = tareaService.buscar(request.tareaId());
        return toResponse(recordatorioRepository.save(new Recordatorio(request.fechaHora(), tarea)));
    }

    public List<RecordatorioResponse> listar() {
        return recordatorioRepository.findAll().stream().map(this::toResponse).toList();
    }

    private RecordatorioResponse toResponse(Recordatorio recordatorio) {
        return new RecordatorioResponse(recordatorio.getId(), recordatorio.getFechaHora(),
                recordatorio.isEnviado(), recordatorio.getTarea().getId());
    }
}
