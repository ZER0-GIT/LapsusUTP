package pe.edu.utp.lapsusutp.backend;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RegistrosController {
    private final RegistrosService service;
    public RegistrosController(RegistrosService service) { this.service = service; }
    public record Estado(boolean activo) {}

    @PatchMapping("/categorias/{id}/estado")
    public ResponseEntity<Void> estadoCategoria(@PathVariable long id, @RequestBody Estado estado) {
        return service.estadoCategoria(id, estado.activo());
    }

    @PatchMapping("/promociones/{id}/estado")
    public ResponseEntity<Void> estadoPromocion(@PathVariable long id, @RequestBody Estado estado) {
        return service.estadoPromocion(id, estado.activo());
    }

    @DeleteMapping("/usuarios/{id}/eliminar")
    public ResponseEntity<?> eliminarUsuario(@PathVariable long id, @AuthenticationPrincipal AuthController.Identidad admin) {
        return service.eliminarUsuario(id, admin.id());
    }

    @DeleteMapping("/categorias/{id}/eliminar")
    public ResponseEntity<?> eliminarCategoria(@PathVariable long id) { return service.eliminarCategoria(id); }

    @DeleteMapping("/computadoras/{id}/eliminar")
    public ResponseEntity<?> eliminarComputadora(@PathVariable long id) { return service.eliminarComputadora(id); }

    @DeleteMapping("/promociones/{id}/eliminar")
    public ResponseEntity<?> eliminarPromocion(@PathVariable long id) { return service.eliminarPromocion(id); }
}
