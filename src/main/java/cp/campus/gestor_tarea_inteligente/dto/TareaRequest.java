package cp.campus.gestor_tarea_inteligente.dto;

import cp.campus.gestor_tarea_inteligente.entity.Tarea.Prioridad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TareaRequest(
        @NotBlank
        @Size(max = 100)
        String titulo,

        @Size(max = 500)
        String descripcion,

        @NotNull
        LocalDate fechaEntrega,

        @NotNull
        Prioridad prioridad,

        @NotNull
        Long usuarioId,

        @NotNull
        Long categoriaId
) {
}
