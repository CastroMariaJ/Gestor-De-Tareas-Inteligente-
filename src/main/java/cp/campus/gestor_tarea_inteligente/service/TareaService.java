package cp.campus.gestor_tarea_inteligente.service;

import cp.campus.gestor_tarea_inteligente.dto.TareaRequest;
import cp.campus.gestor_tarea_inteligente.dto.TareaResponse;
import cp.campus.gestor_tarea_inteligente.entity.Categoria;
import cp.campus.gestor_tarea_inteligente.entity.Tarea;
import cp.campus.gestor_tarea_inteligente.entity.Usuario;
import cp.campus.gestor_tarea_inteligente.repository.TareaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TareaService {
    private final TareaRepository tareaRepository;
    private final UsuarioService usuarioService;
    private final CategoriaService categoriaService;

    public TareaResponse crear(TareaRequest request) {
        Usuario usuario = usuarioService.buscar(request.usuarioId());
        Categoria categoria = categoriaService.buscar(request.categoriaId());
        Tarea tarea = new Tarea(request.titulo().trim(), request.descripcion(), request.fechaEntrega(),
                request.prioridad(), usuario, categoria);
        return toResponse(tareaRepository.save(tarea));
    }

    public List<TareaResponse> listar() {
        return tareaRepository.findAll().stream().map(this::toResponse).toList();
    }

    public TareaResponse consultar(Long id) {
        return toResponse(buscar(id));
    }

    public TareaResponse actualizar(Long id, TareaRequest request) {
        Tarea tarea = buscar(id);
        Usuario usuario = usuarioService.buscar(request.usuarioId());
        Categoria categoria = categoriaService.buscar(request.categoriaId());
        tarea.actualizar(request.titulo().trim(), request.descripcion(), request.fechaEntrega(),
                request.prioridad(), usuario, categoria);
        return toResponse(tarea);
    }

    public TareaResponse completar(Long id) {
        Tarea tarea = buscar(id);
        tarea.marcarComoCompletada();
        return toResponse(tarea);
    }

    public List<TareaResponse> recomendaciones() {
        return tareaRepository.findAll().stream()
                .filter(tarea -> !tarea.isCompletado())
                .sorted(Comparator.comparing(Tarea::getPrioridad).reversed()
                        .thenComparing(Tarea::getFechaEntrega))
                .map(this::toResponse)
                .toList();
    }

    Tarea buscar(Long id) {
        return tareaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));
    }

    private TareaResponse toResponse(Tarea tarea) {
        return new TareaResponse(tarea.getId(), tarea.getTitulo(), tarea.getDescripcion(), tarea.getFechaEntrega(),
                tarea.getPrioridad(), tarea.isCompletado(), tarea.getUsuario().getId(), tarea.getUsuario().getNombre(),
                tarea.getCategoria().getId(), tarea.getCategoria().getNombre());
    }
}
