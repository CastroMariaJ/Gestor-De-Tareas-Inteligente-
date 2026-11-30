package cp.campus.gestor_tarea_inteligente.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDate;

@Entity
@Table(name = "tareas")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@DynamicUpdate
public class Tarea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String titulo;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false)
    private LocalDate fechaEntrega;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Prioridad prioridad;

    @Column(nullable = false)
    private boolean completado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    public Tarea(String titulo, String descripcion, LocalDate fechaEntrega, Prioridad prioridad,
                 Usuario usuario, Categoria categoria) {
        actualizar(titulo, descripcion, fechaEntrega, prioridad, usuario, categoria);
        this.completado = false;
    }

    public void actualizar(String titulo, String descripcion, LocalDate fechaEntrega, Prioridad prioridad,
                           Usuario usuario, Categoria categoria) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.fechaEntrega = fechaEntrega;
        this.prioridad = prioridad;
        this.usuario = usuario;
        this.categoria = categoria;
    }

    public void marcarComoCompletada() {
        this.completado = true;
    }

    public enum Prioridad {
        BAJA,
        MEDIA,
        ALTA
    }
}
