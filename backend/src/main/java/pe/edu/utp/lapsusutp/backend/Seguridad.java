package pe.edu.utp.lapsusutp.backend;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class Seguridad {
    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http) throws Exception {
        var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        var handler = new CsrfTokenRequestAttributeHandler();
        http.csrf(c -> c.csrfTokenRepository(csrf).csrfTokenRequestHandler(handler));
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/api/v1/auth/csrf", "/api/v1/auth/login", "/", "/index.html", "/*.js", "/*.css", "/*.ico").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/categorias/**", "/api/v1/computadoras/**").hasAnyRole("ADMIN", "OPERADOR")
                .requestMatchers("/api/v1/categorias/**").hasRole("ADMIN")
                .requestMatchers("/api/v1/usuarios/**", "/api/v1/computadoras/**").hasRole("ADMIN")
                .requestMatchers("/api/v1/promociones/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/clientes/{id}/saldo").hasAnyRole("ADMIN", "OPERADOR")
                .requestMatchers("/api/v1/recargas/**", "/api/v1/clientes").hasAnyRole("ADMIN", "OPERADOR")
                .requestMatchers("/api/v1/auth/me", "/api/v1/auth/logout").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/sesiones").authenticated()
                .requestMatchers("/api/v1/sesiones/**").hasAnyRole("ADMIN", "OPERADOR")
                .requestMatchers(HttpMethod.GET, "/api/v1/reportes").hasAnyRole("ADMIN", "OPERADOR")
                .requestMatchers(HttpMethod.GET, "/api/v1/pagos", "/api/v1/billetera", "/api/v1/notificaciones").authenticated()
                .requestMatchers("/api/**").denyAll()
                .anyRequest().permitAll());
        http.exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> res.sendError(401))
                .accessDeniedHandler((req, res, ex) -> res.sendError(403)));
        http.logout(l -> l.logoutUrl("/api/v1/auth/logout").logoutSuccessHandler((req, res, auth) -> res.setStatus(204)));
        return http.build();
    }
}
