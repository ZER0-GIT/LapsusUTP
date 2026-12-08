package pe.edu.utp.lapsusutp.backend;

import java.sql.SQLException;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.lapsusutp.dto.SesionDTO;

@RestController
@RequestMapping("/api/v1/sesiones")
public class SesionesController {
    private final Operaciones service;
    public SesionesController(Operaciones service) { this.service = service; }
    public record Accion(String metodo) {}
    @GetMapping
    public List<SesionDTO> listar(@AuthenticationPrincipal AuthController.Identidad usuario) throws SQLException {
        return service.listar("CLIENTE".equals(usuario.rol()) ? usuario.id() : null);
    }
    @PostMapping
    public SesionDTO iniciar(@RequestBody Operaciones.Inicio datos, @AuthenticationPrincipal AuthController.Identidad usuario) throws SQLException {
        return service.iniciar(datos, usuario.id());
    }
    @PostMapping("/{id}/{accion}")
    public SesionDTO controlar(@PathVariable long id, @PathVariable String accion, @RequestBody Accion datos,
            @AuthenticationPrincipal AuthController.Identidad usuario) throws SQLException {
        return service.controlar(id, usuario.id(), accion, datos.metodo());
    }
    public record Destino(long idComputadora) {}
    @PostMapping("/{id}/transferir")
    public SesionDTO transferir(@PathVariable long id, @RequestBody Destino datos,
            @AuthenticationPrincipal AuthController.Identidad usuario) throws SQLException {
        return service.transferir(id, datos.idComputadora(), usuario.id());
    }
}
