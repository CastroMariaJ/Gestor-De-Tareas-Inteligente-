package cp.campus.gestor_tarea_inteligente;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

final class IdentidadPrueba {
    private IdentidadPrueba() {
    }

    static RequestPostProcessor usuario(long id) {
        return jwt().jwt(token -> token.subject(Long.toString(id)))
                .authorities(new SimpleGrantedAuthority("ROLE_USUARIO"));
    }
}
