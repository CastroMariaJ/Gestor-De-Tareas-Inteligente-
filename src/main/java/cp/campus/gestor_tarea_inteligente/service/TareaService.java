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

    public TareaResponse crear(TareaRequest request, Long usuarioId) {
        validarPropietario(request, usuarioId);
        Usuario usuario = usuarioService.buscar(usuarioId);
        Categoria categoria = categoriaService.buscar(request.categoriaId());
        Tarea tarea = new Tarea(request.titulo().trim(), request.descripcion(), request.fechaEntrega(),
                request.prioridad(), usuario, categoria);
        return toResponse(tareaRepository.save(tarea));
    }

    public List<TareaResponse> listar(Long usuarioId) {
        return tareaRepository.findAllByUsuario_Id(usuarioId).stream().map(this::toResponse).toList();
    }

    public TareaResponse consultar(Long id, Long usuarioId) {
        return toResponse(buscar(id, usuarioId));
    }

    public TareaResponse actualizar(Long id, TareaRequest request, Long usuarioId) {
        Tarea tarea = buscar(id, usuarioId);
        validarPropietario(request, usuarioId);
        Categoria categoria = categoriaService.buscar(request.categoriaId());
        tarea.actualizar(request.titulo().trim(), request.descripcion(), request.fechaEntrega(),
                request.prioridad(), categoria);
        return toResponse(tarea);
    }

    public TareaResponse completar(Long id, Long usuarioId) {
        Tarea tarea = buscar(id, usuarioId);
        tarea.marcarComoCompletada();
        return toResponse(tarea);
    }

    public List<TareaResponse> recomendaciones(Long usuarioId) {
        return tareaRepository.findAllByUsuario_Id(usuarioId).stream()
                .filter(tarea -> !tarea.isCompletado())
                .sorted(Comparator.comparing(Tarea::getPrioridad).reversed()
                        .thenComparing(Tarea::getFechaEntrega))
                .map(this::toResponse)
                .toList();
    }

    Tarea buscar(Long id, Long usuarioId) {
        return tareaRepository.findByIdAndUsuario_Id(id, usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tarea no encontrada"));
    }

    private void validarPropietario(TareaRequest request, Long usuarioId) {
        if (request.usuarioId() != null && !request.usuarioId().equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes asignarte tus propias tareas");
        }
    }

    private TareaResponse toResponse(Tarea tarea) {
        return new TareaResponse(tarea.getId(), tarea.getTitulo(), tarea.getDescripcion(), tarea.getFechaEntrega(),
                tarea.getPrioridad(), tarea.isCompletado(), tarea.getUsuario().getId(), tarea.getUsuario().getNombre(),
                tarea.getCategoria().getId(), tarea.getCategoria().getNombre());
    }
}
