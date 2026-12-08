package pe.edu.utp.lapsusutp.backend;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recargas")
public class RecargaController {
    private final BilleteraService service;
    public RecargaController(BilleteraService service) { this.service = service; }
    @GetMapping("/promocion")
    public ResponseEntity<BilleteraService.Oferta> promocion(@RequestParam java.math.BigDecimal monto) {
        return service.mejorPromocion(monto).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping public ResponseEntity<?> crear(@RequestBody BilleteraService.Recarga datos) {
        return ResponseEntity.status(201).body(Map.of("idPago", service.recargar(datos)));
    }
}
