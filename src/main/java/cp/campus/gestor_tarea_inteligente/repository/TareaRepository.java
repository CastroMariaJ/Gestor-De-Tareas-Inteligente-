package cp.campus.gestor_tarea_inteligente.repository;

import cp.campus.gestor_tarea_inteligente.entity.Tarea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TareaRepository extends JpaRepository<Tarea, Long > {
    List<Tarea> findAllByUsuario_Id(Long usuarioId);

    Optional<Tarea> findByIdAndUsuario_Id(Long id, Long usuarioId);
}
