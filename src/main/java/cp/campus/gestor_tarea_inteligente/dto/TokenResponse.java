package cp.campus.gestor_tarea_inteligente.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
