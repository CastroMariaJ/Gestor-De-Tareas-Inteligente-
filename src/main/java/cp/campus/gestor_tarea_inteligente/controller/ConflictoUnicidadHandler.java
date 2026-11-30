package cp.campus.gestor_tarea_inteligente.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

@RestControllerAdvice(assignableTypes = {UsuarioController.class, CategoriaController.class})
public class ConflictoUnicidadHandler {
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail resolver(DataIntegrityViolationException error) {
        if (error.getMostSpecificCause() instanceof SQLException causa && "23505".equals(causa.getSQLState())) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "El valor ya está registrado");
        }
        throw error;
    }
}
