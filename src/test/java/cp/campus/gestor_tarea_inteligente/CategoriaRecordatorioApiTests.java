package cp.campus.gestor_tarea_inteligente;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class CategoriaRecordatorioApiTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager entityManager;

    private long usuarioActual = 1;

    @Test
    void creaTareaYRecordatorioConSusReferencias() throws Exception {
        long usuarioId = crear("/api/usuarios", """
                {"nombre":"Ana","email":"recordatorio@example.test","telefono":"3001234567","password":"ClaveTemporal2026!"}
                """);
        usuarioActual = usuarioId;
        long categoriaId = crear("/api/categorias", """
                {"nombre":"Entregas"}
                """);
        long tareaId = crear("/api/tareas", """
                {"titulo":"Entrega","fechaEntrega":"2026-12-20","prioridad":"ALTA","usuarioId":%d,"categoriaId":%d}
                """.formatted(usuarioId, categoriaId));
        LocalDateTime fechaHora = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
        long recordatorioId = crear("/api/recordatorios", """
                {"fechaHora":"%s","tareaId":%d}
                """.formatted(fechaHora, tareaId));

        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/api/tareas/{id}", tareaId).with(IdentidadPrueba.usuario(usuarioActual)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuarioId").value(usuarioId))
                .andExpect(jsonPath("$.categoriaId").value(categoriaId));
        mvc.perform(get("/api/recordatorios").with(IdentidadPrueba.usuario(usuarioActual)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d && @.tareaId == %d && @.enviado == false)]",
                        recordatorioId, tareaId).isNotEmpty());
    }

    @Test
    void consultaCategoriasYRechazaDuplicados() throws Exception {
        long categoriaId = crear("/api/categorias", """
                {"nombre":"Entregas"}
                """);
        mvc.perform(get("/api/categorias/{id}", categoriaId).with(IdentidadPrueba.usuario(usuarioActual)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Entregas"));
        mvc.perform(get("/api/categorias").with(IdentidadPrueba.usuario(usuarioActual)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]", categoriaId).isNotEmpty());
        mvc.perform(post("/api/categorias").with(IdentidadPrueba.usuario(usuarioActual)).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":" Entregas "}
                        """))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/categorias/{id}", Long.MAX_VALUE).with(IdentidadPrueba.usuario(usuarioActual)))
                .andExpect(status().isNotFound());
    }

    @Test
    void validaFechaYReferenciaDelRecordatorio() throws Exception {
        mvc.perform(post("/api/recordatorios").with(IdentidadPrueba.usuario(usuarioActual)).contentType(MediaType.APPLICATION_JSON).content("""
                        {"fechaHora":"2000-01-01T12:00:00","tareaId":1}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/recordatorios").with(IdentidadPrueba.usuario(usuarioActual)).contentType(MediaType.APPLICATION_JSON).content("""
                        {"fechaHora":"%s"}
                        """.formatted(LocalDateTime.now().plusDays(1))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/recordatorios").with(IdentidadPrueba.usuario(usuarioActual)).contentType(MediaType.APPLICATION_JSON).content("""
                        {"fechaHora":"%s","tareaId":%d}
                        """.formatted(LocalDateTime.now().plusDays(1), Long.MAX_VALUE)))
                .andExpect(status().isNotFound());
    }

    private long crear(String ruta, String cuerpo) throws Exception {
        String respuesta = mvc.perform(post(ruta).with(IdentidadPrueba.usuario(usuarioActual)).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(respuesta, "$.id");
        return id.longValue();
    }
}
