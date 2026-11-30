package cp.campus.gestor_tarea_inteligente.service;

import cp.campus.gestor_tarea_inteligente.dto.UsuarioResponse;
import cp.campus.gestor_tarea_inteligente.entity.Usuario;
import cp.campus.gestor_tarea_inteligente.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UsuarioService {
    private final UsuarioRepository usuarioRepository;

    public UsuarioResponse consultar(Long id) {
        return toResponse(buscar(id));
    }

    Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    UsuarioResponse toResponse(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getTelefono());
    }
}
