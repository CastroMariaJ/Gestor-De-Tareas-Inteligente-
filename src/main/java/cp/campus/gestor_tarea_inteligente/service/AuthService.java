package cp.campus.gestor_tarea_inteligente.service;

import cp.campus.gestor_tarea_inteligente.dto.LoginRequest;
import cp.campus.gestor_tarea_inteligente.dto.TokenResponse;
import cp.campus.gestor_tarea_inteligente.dto.UsuarioRequest;
import cp.campus.gestor_tarea_inteligente.dto.UsuarioResponse;
import cp.campus.gestor_tarea_inteligente.entity.Usuario;
import cp.campus.gestor_tarea_inteligente.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {
    private final UsuarioRepository repositorio;
    private final UsuarioService usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;
    private final String hashSimulado;

    public AuthService(UsuarioRepository repositorio, UsuarioService usuarios,
                       PasswordEncoder passwordEncoder, JwtService jwt) {
        this.repositorio = repositorio;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
        this.hashSimulado = passwordEncoder.encode("comprobacion sin cuenta asociada");
    }

    public UsuarioResponse registrar(UsuarioRequest request) {
        validarLongitud(request.password());
        String email = normalizarCorreo(request.email());
        if (repositorio.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        Usuario usuario = new Usuario(request.nombre().trim(), email, request.telefono().trim(),
                passwordEncoder.encode(request.password()));
        return usuarios.toResponse(repositorio.save(usuario));
    }

    public TokenResponse iniciarSesion(LoginRequest request) {
        validarLongitud(request.password());
        var usuario = repositorio.findByEmailAndPasswordHashIsNotNull(normalizarCorreo(request.email()));
        String hash = usuario.map(Usuario::getPasswordHash).orElse(hashSimulado);
        if (!passwordEncoder.matches(request.password(), hash) || usuario.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }
        return jwt.emitir(usuario.orElseThrow().getId());
    }

    private static String normalizarCorreo(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validarLongitud(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña no puede superar 72 bytes UTF-8");
        }
    }
}
