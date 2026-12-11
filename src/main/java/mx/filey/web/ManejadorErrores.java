package mx.filey.web;

import java.util.Map;
import mx.filey.excepciones.FileyException;
import mx.filey.excepciones.RegistroNoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduce las MISMAS excepciones del paquete excepciones a respuestas HTTP:
 *   RegistroNoEncontradoException -> 404,  cualquier otra FileyException -> 400.
 */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(RegistroNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(RegistroNoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(FileyException.class)
    public ResponseEntity<Map<String, String>> errorLogico(FileyException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
