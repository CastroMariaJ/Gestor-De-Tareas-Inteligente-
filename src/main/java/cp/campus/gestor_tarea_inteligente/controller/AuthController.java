package cp.campus.gestor_tarea_inteligente.controller;

import cp.campus.gestor_tarea_inteligente.dto.LoginRequest;
import cp.campus.gestor_tarea_inteligente.dto.TokenResponse;
import cp.campus.gestor_tarea_inteligente.dto.UsuarioRequest;
import cp.campus.gestor_tarea_inteligente.dto.UsuarioResponse;
import cp.campus.gestor_tarea_inteligente.service.AuthService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping({"/api/auth/registro", "/api/usuarios"})
    @ApiResponse(responseCode = "201", description = "Usuario creado", useReturnTypeSchema = true)
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody UsuarioRequest request) {
        UsuarioResponse usuario = auth.registrar(request);
        return ResponseEntity.created(URI.create("/api/usuarios/" + usuario.id())).body(usuario);
    }

    @PostMapping("/api/auth/login")
    public TokenResponse iniciarSesion(@Valid @RequestBody LoginRequest request) {
        return auth.iniciarSesion(request);
    }
}
