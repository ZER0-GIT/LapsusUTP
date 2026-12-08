package pe.edu.utp.lapsusutp.backend;

import java.time.LocalDate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ConsultasController {
    private final ConsultasRepository consultas;
    public ConsultasController(ConsultasRepository consultas) { this.consultas = consultas; }
    @GetMapping("/pagos")
    public Object pagos(@AuthenticationPrincipal AuthController.Identidad usuario) {
        return consultas.pagos(cliente(usuario));
    }
    @GetMapping("/clientes/{id}/saldo")
    public org.springframework.http.ResponseEntity<?> saldoCliente(@PathVariable long id) {
        return consultas.saldoCliente(id)
                .map(saldo -> org.springframework.http.ResponseEntity.ok(java.util.Map.of("saldo", saldo)))
                .orElseGet(() -> org.springframework.http.ResponseEntity.notFound().build());
    }

    @GetMapping("/billetera")
    public Object billetera(@AuthenticationPrincipal AuthController.Identidad usuario) {
        return consultas.billetera(usuario.id());
    }
    @GetMapping("/notificaciones")
    public Object avisos(@AuthenticationPrincipal AuthController.Identidad usuario) {
        return consultas.avisos(cliente(usuario));
    }
    @GetMapping("/reportes")
    public Object reportes(@RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
        return consultas.ingresos(desde, hasta);
    }
    private Long cliente(AuthController.Identidad usuario) {
        return "CLIENTE".equals(usuario.rol()) ? usuario.id() : null;
    }
}
