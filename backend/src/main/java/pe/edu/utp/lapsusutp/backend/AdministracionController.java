package pe.edu.utp.lapsusutp.backend;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDTO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;

@RestController
@RequestMapping("/api/v1")
public class AdministracionController {
    private final LapsusService service;
    public AdministracionController(LapsusService service) { this.service = service; }
    public record NuevoUsuario(UsuarioDatosDTO datos, String contrasena) { }
    public record Clave(String contrasena) { }
    public record Estado(boolean habilitada) { }
    public record Cuenta(long id, String nombre, String correo) { }

    @GetMapping("/clientes")
    public List<Cuenta> clientes(@RequestParam(defaultValue = "") String buscar) throws SQLException {
        String consulta = buscar.strip().toLowerCase(java.util.Locale.ROOT);
        if (consulta.length() < 2) return List.of();
        return service.usuarios().stream()
                .filter(u -> u.activo() && "CLIENTE".equals(u.rol()))
                .map(u -> new Cuenta(u.idUsuario(), u.nombres() + " " + u.apellidos(), u.username()))
                .filter(c -> c.nombre().toLowerCase(java.util.Locale.ROOT).contains(consulta) || c.correo().contains(consulta))
                .limit(20).toList();
    }

    @PostMapping("/clientes")
    public ResponseEntity<?> cliente(@RequestBody NuevoUsuario usuario) throws SQLException {
        if (usuario.datos() == null || usuario.contrasena() == null) return ResponseEntity.badRequest().build();
        var datos = usuario.datos();
        return ResponseEntity.status(201).body(Map.of("id", service.crearUsuario(
                new UsuarioDatosDTO(datos.nombres(), datos.apellidos(), datos.username(), "CLIENTE"),
                usuario.contrasena().toCharArray())));
    }

    @GetMapping("/usuarios") public List<UsuarioDTO> usuarios() throws SQLException { return service.usuarios(); }
    @PostMapping("/usuarios") public ResponseEntity<?> usuario(@RequestBody NuevoUsuario usuario) throws SQLException {
        if (usuario.contrasena() == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.status(201).body(Map.of("id", service.crearUsuario(usuario.datos(), usuario.contrasena().toCharArray())));
    }
    @PutMapping("/usuarios/{id}") public ResponseEntity<Void> usuario(@PathVariable long id, @RequestBody UsuarioDatosDTO datos) throws SQLException {
        return respuesta(service.actualizarUsuario(id, datos));
    }
    @PutMapping("/usuarios/{id}/contrasena") public ResponseEntity<Void> clave(@PathVariable long id, @RequestBody Clave clave) throws SQLException {
        if (clave.contrasena() == null) return ResponseEntity.badRequest().build();
        return respuesta(service.cambiarClave(id, clave.contrasena().toCharArray()));
    }
    public record EstadoUsuario(boolean activo) { }
    @PatchMapping("/usuarios/{id}/estado")
    public ResponseEntity<Void> estadoUsuario(@PathVariable long id, @RequestBody EstadoUsuario estado,
            @org.springframework.security.core.annotation.AuthenticationPrincipal AuthController.Identidad administrador) throws SQLException {
        if (!estado.activo() && administrador.id() == id) return ResponseEntity.badRequest().build();
        return respuesta(service.cambiarEstadoUsuario(id, estado.activo()));
    }

    @DeleteMapping("/usuarios/{id}") public ResponseEntity<Void> desactivar(@PathVariable long id) throws SQLException { return respuesta(service.desactivarUsuario(id)); }
    @PostMapping("/computadoras") public ResponseEntity<?> computadora(@RequestBody ComputadoraDatosDTO datos) throws SQLException {
        return ResponseEntity.status(201).body(Map.of("id", service.crearComputadora(datos)));
    }
    @PutMapping("/computadoras/{id}") public ResponseEntity<Void> computadora(@PathVariable long id, @RequestBody ComputadoraDatosDTO datos) throws SQLException {
        return respuesta(service.actualizarComputadora(id, datos));
    }
    @PatchMapping("/computadoras/{id}/estado") public ResponseEntity<Void> estado(@PathVariable long id, @RequestBody Estado estado) throws SQLException {
        return respuesta(service.habilitarComputadora(id, estado.habilitada()));
    }
    private ResponseEntity<Void> respuesta(boolean encontrada) { return encontrada ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build(); }
}
