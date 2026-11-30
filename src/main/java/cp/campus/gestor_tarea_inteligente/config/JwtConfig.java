package cp.campus.gestor_tarea_inteligente.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

@Configuration
class JwtConfig {
    @Bean
    SecretKey jwtSecretKey(@Value("${app.jwt.secret-base64}") String secretoBase64) {
        byte[] secreto = Base64.getDecoder().decode(secretoBase64);
        if (secreto.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET_BASE64 debe representar al menos 32 bytes aleatorios");
        }
        return new SecretKeySpec(secreto, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey secreto) {
        return NimbusJwtEncoder.withSecretKey(secreto).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey secreto, @Value("${app.jwt.issuer}") String emisor,
                          @Value("${app.jwt.audience}") String audiencia) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secreto).macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator fechas = new JwtTimestampValidator(Duration.ZERO);
        fechas.setAllowEmptyExpiryClaim(false);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                fechas,
                new JwtIssuerValidator(emisor),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, valores ->
                        valores != null && valores.contains(audiencia)),
                new JwtClaimValidator<String>(JwtClaimNames.SUB, JwtConfig::esIdDeUsuario)));
        return decoder;
    }

    private static boolean esIdDeUsuario(String subject) {
        try {
            return Long.parseLong(subject) > 0;
        } catch (NumberFormatException error) {
            return false;
        }
    }
}
