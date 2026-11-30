package cp.campus.gestor_tarea_inteligente;

import cp.campus.gestor_tarea_inteligente.entity.Categoria;
import cp.campus.gestor_tarea_inteligente.entity.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class TareaApiTests {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager entityManager;

    private Usuario usuario;
    private Categoria categoria;

    @BeforeEach
    void crearReferencias() {
        usuario = new Usuario("Ana", "tarea@example.test", "3001234567");
        categoria = new Categoria("Estudio");
        entityManager.persist(usuario);
        entityManager.persist(categoria);
    }

    @Test
    void creaTareaPendienteYLaLista() throws Exception {
        String ubicacion = crearTarea();

        recargarDesdeBase();

        mvc.perform(get(ubicacion).with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Estudiar Spring"))
                .andExpect(jsonPath("$.descripcion").value("Repasar los DTO"))
                .andExpect(jsonPath("$.usuarioId").value(usuario.getId()))
                .andExpect(jsonPath("$.nombreUsuario").value("Ana"))
                .andExpect(jsonPath("$.categoriaId").value(categoria.getId()))
                .andExpect(jsonPath("$.nombreCategoria").value("Estudio"))
                .andExpect(jsonPath("$.completado").value(false));

        mvc.perform(get("/api/tareas").with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.titulo == 'Estudiar Spring')]").isNotEmpty());
    }

    @Test
    void finalizaYConservaElEstadoAlActualizar() throws Exception {
        String ubicacion = crearTarea();

        mvc.perform(patch(ubicacion + "/finalizar").with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completado").value(true));

        recargarDesdeBase();

        mvc.perform(post(ubicacion + "/completar").with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completado").value(true));

        Categoria otraCategoria = new Categoria("Proyecto");
        entityManager.persist(otraCategoria);
        mvc.perform(put(ubicacion).with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content(
                        tarea("Estudiar JPA", "ALTA", "2026-12-21", usuario.getId(), otraCategoria.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriaId").value(otraCategoria.getId()))
                .andExpect(jsonPath("$.completado").value(true));

        recargarDesdeBase();

        mvc.perform(get(ubicacion).with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Estudiar JPA"))
                .andExpect(jsonPath("$.prioridad").value("ALTA"))
                .andExpect(jsonPath("$.categoriaId").value(otraCategoria.getId()))
                .andExpect(jsonPath("$.completado").value(true));
    }

    @Test
    void rechazaTareaSinReferenciasYConPrioridadAntigua() throws Exception {
        mvc.perform(post("/api/tareas").with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content("""
                        {"titulo":"Estudiar Spring","fechaEntrega":"2026-12-20","prioridad":"MEDIA"}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/tareas").with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content(
                        tarea("Estudiar Spring", "Media", "2026-12-20", usuario.getId(), categoria.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aceptaDescripcionOpcionalYRechazaReferenciasQueNoExisten() throws Exception {
        mvc.perform(post("/api/tareas").with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content("""
                        {"titulo":"Sin descripción","fechaEntrega":"2026-12-20","prioridad":"MEDIA","usuarioId":%d,"categoriaId":%d}
                        """.formatted(usuario.getId(), categoria.getId())))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/tareas").with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content(
                        tarea("Estudiar Spring", "MEDIA", "2026-12-20", Long.MAX_VALUE, categoria.getId())))
                .andExpect(status().isForbidden());

        String ubicacion = crearTarea();
        mvc.perform(put(ubicacion).with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content(
                        tarea("Estudiar Spring", "MEDIA", "2026-12-20", usuario.getId(), Long.MAX_VALUE)))
                .andExpect(status().isNotFound());
    }

    @Test
    void recomiendaSoloPendientesPorPrioridadYFecha() throws Exception {
        crearTarea("Baja", "BAJA", "2026-12-19");
        crearTarea("Alta posterior", "ALTA", "2026-12-23");
        crearTarea("Alta próxima", "ALTA", "2026-12-20");
        String completada = crearTarea("Completada", "ALTA", "2026-12-18");
        mvc.perform(post(completada + "/completar").with(IdentidadPrueba.usuario(usuario.getId()))).andExpect(status().isOk());
        recargarDesdeBase();

        mvc.perform(get("/api/tareas/recomendadas").with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].titulo").value(
                        contains("Alta próxima", "Alta posterior", "Baja")));
    }

    @Test
    void devuelve404SiLaTareaNoExiste() throws Exception {
        mvc.perform(get("/api/tareas/{id}", Long.MAX_VALUE).with(IdentidadPrueba.usuario(usuario.getId())))
                .andExpect(status().isNotFound())
                .andExpect(result -> assertInstanceOf(ResponseStatusException.class, result.getResolvedException()));
    }

    private String crearTarea() throws Exception {
        return crearTarea("Estudiar Spring", "MEDIA", "2026-12-20");
    }

    private String crearTarea(String titulo, String prioridad, String fecha) throws Exception {
        return mvc.perform(post("/api/tareas").with(IdentidadPrueba.usuario(usuario.getId())).contentType(MediaType.APPLICATION_JSON).content(
                        tarea(titulo, prioridad, fecha, usuario.getId(), categoria.getId())))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getHeader("Location");
    }

    private String tarea(String titulo, String prioridad, String fecha, Long usuarioId, Long categoriaId) {
        return """
                {"titulo":"%s","descripcion":"Repasar los DTO","fechaEntrega":"%s","prioridad":"%s","usuarioId":%d,"categoriaId":%d}
                """.formatted(titulo, fecha, prioridad, usuarioId, categoriaId);
    }

    private void recargarDesdeBase() {
        entityManager.flush();
        entityManager.clear();
    }
}
