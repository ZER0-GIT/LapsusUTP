package pe.edu.utp.lapsusutp.backend;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/promociones")
public class PromocionController {
    private final PromocionService service;
    public PromocionController(PromocionService service) { this.service = service; }
    @GetMapping public List<Promocion> listar() { return service.listar(); }
    @PostMapping public ResponseEntity<Promocion> crear(@RequestBody Promocion datos) { return ResponseEntity.status(201).body(service.crear(datos)); }
    @PutMapping("/{id}") public ResponseEntity<Void> actualizar(@PathVariable long id, @RequestBody Promocion datos) {
        return service.actualizar(id, datos) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> desactivar(@PathVariable long id) {
        return service.desactivar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
