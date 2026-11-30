package cp.campus.gestor_tarea_inteligente;

import cp.campus.gestor_tarea_inteligente.entity.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class UsuarioApiTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void creaUsuarioYLoRecupera() throws Exception {
        String ubicacion = mvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","email":"ana@example.test","telefono":"+57 3001234567","password":"ClaveTemporal2026!"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getHeader("Location");

        entityManager.flush();
        entityManager.clear();
        long id = Long.parseLong(ubicacion.substring(ubicacion.lastIndexOf('/') + 1));

        mvc.perform(get(ubicacion).with(IdentidadPrueba.usuario(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@example.test"))
                .andExpect(jsonPath("$.telefono").value("+57 3001234567"));

        mvc.perform(get("/api/usuarios").with(IdentidadPrueba.usuario(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'ana@example.test')]").isNotEmpty());
    }

    @Test
    void rechazaCorreoInvalido() throws Exception {
        mvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","email":"no-es-correo","telefono":"3001234567","password":"ClaveTemporal2026!"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rechazaTelefonoQueExcedeLaColumna() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Ana","email":"ana@example.test","telefono":"123456789012345678901","password":"ClaveTemporal2026!"}
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rechazaCorreoDuplicadoSinImportarMayusculas() throws Exception {
        entityManager.persist(new Usuario("Ana", "Ana@Example.test", "3001234567"));
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Ana","email":"ana@example.test","telefono":"3001234567","password":"ClaveTemporal2026!"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void devuelve404SiElUsuarioNoExiste() throws Exception {
        mvc.perform(get("/api/usuarios/{id}", Long.MAX_VALUE).with(IdentidadPrueba.usuario(1)))
                .andExpect(status().isNotFound())
                .andExpect(result -> assertInstanceOf(ResponseStatusException.class, result.getResolvedException()));
    }
}
