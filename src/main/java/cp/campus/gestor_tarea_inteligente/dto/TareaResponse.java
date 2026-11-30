package cp.campus.gestor_tarea_inteligente.dto;

import cp.campus.gestor_tarea_inteligente.entity.Tarea.Prioridad;

import java.time.LocalDate;

public record TareaResponse(
        Long id,
        String titulo,
        String descripcion,
        LocalDate fechaEntrega,
        Prioridad prioridad,
        boolean completado,
        Long usuarioId,
        String nombreUsuario,
        Long categoriaId,
        String nombreCategoria

) {
}
