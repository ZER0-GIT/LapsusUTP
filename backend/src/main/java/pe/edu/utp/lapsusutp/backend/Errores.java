package pe.edu.utp.lapsusutp.backend;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pe.edu.utp.lapsusutp.service.ValidacionException;

@RestControllerAdvice
public class Errores {
    @ExceptionHandler(ValidacionException.class)
    ResponseEntity<Map<String, String>> validacion(ValidacionException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
