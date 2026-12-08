package pe.edu.utp.lapsusutp.backend;

import java.sql.SQLException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;

@RestController
@RequestMapping("/api/v1")
public class CatalogoController {
    private final LapsusService service;
    public CatalogoController(LapsusService service) { this.service = service; }
    @GetMapping("/categorias") public List<CategoriaPC> categorias() throws SQLException { return service.categorias(); }
    @GetMapping("/computadoras") public List<Computadora> computadoras() throws SQLException { return service.computadoras(); }
    @PostMapping("/categorias") public ResponseEntity<?> crear(@RequestBody CategoriaPCDatosDTO datos) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(java.util.Map.of("id", service.crearCategoria(datos)));
    }
    @PutMapping("/categorias/{id}") public ResponseEntity<Void> actualizar(@PathVariable long id, @RequestBody CategoriaPCDatosDTO datos) throws SQLException {
        return service.actualizarCategoria(id, datos) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
    @DeleteMapping("/categorias/{id}") public ResponseEntity<Void> desactivar(@PathVariable long id) throws SQLException {
        return service.desactivarCategoria(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
