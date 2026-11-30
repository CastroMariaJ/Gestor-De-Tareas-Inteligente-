package cp.campus.gestor_tarea_inteligente.service;

import cp.campus.gestor_tarea_inteligente.dto.CategoriaRequest;
import cp.campus.gestor_tarea_inteligente.dto.CategoriaResponse;
import cp.campus.gestor_tarea_inteligente.entity.Categoria;
import cp.campus.gestor_tarea_inteligente.repository.CategoriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {
    private final CategoriaRepository categoriaRepository;

    public CategoriaResponse crear(CategoriaRequest request) {
        String nombre = request.nombre().trim();
        categoriaRepository.findByNombre(nombre).ifPresent(categoria -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La categoría ya existe");
        });
        return toResponse(categoriaRepository.save(new Categoria(nombre)));
    }

    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll().stream().map(this::toResponse).toList();
    }

    public CategoriaResponse consultar(Long id) {
        return toResponse(buscar(id));
    }

    Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
    }

    private CategoriaResponse toResponse(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre());
    }
}
