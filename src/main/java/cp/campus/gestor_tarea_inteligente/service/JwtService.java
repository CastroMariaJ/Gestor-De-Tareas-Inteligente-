package cp.campus.gestor_tarea_inteligente.service;

import cp.campus.gestor_tarea_inteligente.dto.TokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class JwtService {
    private final JwtEncoder encoder;
    private final String emisor;
    private final String audiencia;
    private final long vigencia;

    public JwtService(JwtEncoder encoder, @Value("${app.jwt.issuer}") String emisor,
                      @Value("${app.jwt.audience}") String audiencia,
                      @Value("${app.jwt.ttl-seconds}") long vigencia) {
        if (vigencia <= 0) {
            throw new IllegalArgumentException("JWT_TTL_SECONDS debe ser positivo");
        }
        this.encoder = encoder;
        this.emisor = emisor;
        this.audiencia = audiencia;
        this.vigencia = vigencia;
    }

    public TokenResponse emitir(Long usuarioId) {
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuarioId.toString())
                .issuer(emisor)
                .audience(List.of(audiencia))
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(vigencia))
                .claim("roles", List.of("USUARIO"))
                .build();
        var encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(encabezado, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", vigencia);
    }
}
