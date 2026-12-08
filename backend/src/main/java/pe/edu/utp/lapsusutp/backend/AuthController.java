package pe.edu.utp.lapsusutp.backend;

import java.sql.SQLException;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.lapsusutp.model.Usuario;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final LapsusService service;
    public AuthController(LapsusService service) { this.service = service; }
    public record Credenciales(String correo, String contrasena) { }
    public record Identidad(long id, String nombre, String correo, String rol) { }
    @GetMapping("/csrf") public CsrfToken csrf(CsrfToken token) { return token; }
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Credenciales datos, HttpServletRequest request, HttpServletResponse response) throws SQLException {
        if (datos.correo() == null || datos.contrasena() == null) return ResponseEntity.badRequest().build();
        Usuario usuario = service.autenticar(datos.correo(), datos.contrasena().toCharArray());
        if (usuario == null) return ResponseEntity.status(401).build();
        Identidad identidad = new Identidad(usuario.getIdUsuario(), usuario.getNombres(), usuario.getCorreo(), usuario.getRol());
        var auth = UsernamePasswordAuthenticationToken.authenticated(identidad, null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())));
        request.getSession(true);
        request.changeSessionId();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
        return ResponseEntity.ok(identidad);
    }
    @GetMapping("/me") public Object me(Authentication auth) { return auth.getPrincipal(); }
}
