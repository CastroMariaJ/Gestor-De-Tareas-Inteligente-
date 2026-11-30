package cp.campus.gestor_tarea_inteligente;

import com.jayway.jsonpath.JsonPath;
import cp.campus.gestor_tarea_inteligente.entity.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class SeguridadApiTests {
    private static final String CLAVE_PRUEBA = "Frase para pruebas 2026";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private EntityManager entidades;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void tareasRequierenAutenticacion() throws Exception {
        mvc.perform(get("/api/tareas"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/recordatorios")).andExpect(status().isUnauthorized());
    }

    @Test
    void guardaHashYAutenticaSinExponerCredenciales() throws Exception {
        long id = registrar("sesion@example.test");
        entidades.flush();
        entidades.clear();
        assertTrue(passwordEncoder.matches(CLAVE_PRUEBA, entidades.find(Usuario.class, id).getPasswordHash()));
        String token = iniciarSesion("sesion@example.test");
        mvc.perform(get("/api/usuarios/{id}", id).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sesion@example.test"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"sesion@example.test","password":"Clave incorrecta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void protegeCuentasAnterioresSinReasignarSusDatos() throws Exception {
        Usuario anterior = new Usuario("Legado", "legado@example.test", "3001234567");
        entidades.persist(anterior);
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(datosRegistro("legado@example.test")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(datosLogin("legado@example.test")))
                .andExpect(status().isUnauthorized());
        entidades.flush();
        entidades.clear();
        assertNull(entidades.find(Usuario.class, anterior.getId()).getPasswordHash());
    }

    @Test
    void rechazaFirmaVencimientoAudienciaYRolIncorrectos() throws Exception {
        long id = registrar("token@example.test");
        String valido = iniciarSesion("token@example.test");
        int firma = valido.lastIndexOf('.') + 1;
        String alterado = valido.substring(0, firma) + (valido.charAt(firma) == 'A' ? "B" : "A")
                + valido.substring(firma + 1);
        mvc.perform(get("/api/tareas").header("Authorization", bearer(alterado))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tareas").header("Authorization", bearer("incorrecto"))).andExpect(status().isUnauthorized());
        for (String token : List.of(
                firmar(id, Instant.now().minusSeconds(1), "gestor-web", "USUARIO"),
                firmar(id, Instant.now().plusSeconds(60), "otro-sistema", "USUARIO"))) {
            mvc.perform(get("/api/tareas").header("Authorization", bearer(token)))
                    .andExpect(status().isUnauthorized());
        }
        String sinRol = firmar(id, Instant.now().plusSeconds(60), "gestor-web", "INVITADO");
        mvc.perform(get("/api/tareas").header("Authorization", bearer(sinRol)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/api/tareas").header("Authorization", bearer(valido))).andExpect(status().isOk());
    }

    @Test
    void aislaTareasYRecordatoriosEntreDosCuentas() throws Exception {
        long titular = registrar("titular@example.test");
        long ajeno = registrar("ajeno@example.test");
        String tokenTitular = iniciarSesion("titular@example.test");
        String tokenAjeno = iniciarSesion("ajeno@example.test");
        long categoria = crear(post("/api/categorias").header("Authorization", bearer(tokenTitular)),
                """
                {"nombre":"Catálogo compartido"}
                """);
        mvc.perform(get("/api/categorias/{id}", categoria).header("Authorization", bearer(tokenAjeno)))
                .andExpect(status().isOk());
        String datos = """
                {"titulo":"Preparar entrega","fechaEntrega":"2099-12-20","prioridad":"ALTA","categoriaId":%d}
                """.formatted(categoria);
        long tarea = crear(post("/api/tareas").header("Authorization", bearer(tokenTitular)), datos);
        long recordatorio = crear(post("/api/recordatorios").header("Authorization", bearer(tokenTitular)),
                """
                {"fechaHora":"%s","tareaId":%d}
                """.formatted(LocalDateTime.now().plusDays(1), tarea));
        entidades.flush();
        entidades.clear();
        mvc.perform(get("/api/tareas/{id}", tarea).header("Authorization", bearer(tokenTitular)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuarioId").value(titular));
        mvc.perform(get("/api/recordatorios").header("Authorization", bearer(tokenTitular)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(recordatorio));
        for (String ruta : List.of("/api/tareas", "/api/tareas/recomendadas", "/api/recordatorios")) {
            mvc.perform(get(ruta).header("Authorization", bearer(tokenAjeno)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        }
        mvc.perform(get("/api/usuarios/{id}", titular).header("Authorization", bearer(tokenAjeno)))
                .andExpect(status().isNotFound());
        for (var peticion : List.of(get("/api/tareas/{id}", tarea), put("/api/tareas/{id}", tarea)
                .contentType(MediaType.APPLICATION_JSON).content(datos),
                patch("/api/tareas/{id}/finalizar", tarea), post("/api/tareas/{id}/completar", tarea))) {
            mvc.perform(peticion.header("Authorization", bearer(tokenAjeno))).andExpect(status().isNotFound());
        }
        mvc.perform(post("/api/recordatorios").header("Authorization", bearer(tokenAjeno))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"fechaHora":"%s","tareaId":%d}
                                """.formatted(LocalDateTime.now().plusDays(1), tarea)))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/tareas/{id}", tarea).header("Authorization", bearer(tokenTitular))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(datos.replace("}", ",\"usuarioId\":" + ajeno + "}")))
                .andExpect(status().isForbidden());
    }

    @Test
    void documentaBearerYRestringeCors() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/tareas'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").doesNotExist());
        mvc.perform(options("/api/tareas/1").header("Origin", "http://localhost:5500")
                        .header("Access-Control-Request-Method", "PUT")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"));
        mvc.perform(options("/api/tareas/1").header("Origin", "http://localhost:9999")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private long registrar(String correo) throws Exception {
        return crear(post("/api/auth/registro"), datosRegistro(correo));
    }

    private long crear(MockHttpServletRequestBuilder peticion, String datos) throws Exception {
        String cuerpo = mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(datos))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(cuerpo, "$.id");
        return id.longValue();
    }

    private String iniciarSesion(String correo) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(datosLogin(correo)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.accessToken");
    }

    private String firmar(long id, Instant expira, String audiencia, String rol) {
        var claims = JwtClaimsSet.builder().subject(Long.toString(id)).issuer("gestor-tarea-inteligente")
                .audience(List.of(audiencia)).issuedAt(Instant.now().minusSeconds(60)).expiresAt(expira)
                .claim("roles", List.of(rol)).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String datosRegistro(String correo) {
        return """
                {"nombre":"Persona de prueba","email":"%s","telefono":"3001234567","password":"%s","rol":"ADMIN"}
                """.formatted(correo, CLAVE_PRUEBA);
    }

    private static String datosLogin(String correo) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(correo, CLAVE_PRUEBA);
    }
}
