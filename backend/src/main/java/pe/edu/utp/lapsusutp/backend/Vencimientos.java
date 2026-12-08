package pe.edu.utp.lapsusutp.backend;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Vencimientos {
    private final JdbcTemplate jdbc;
    private final Operaciones operaciones;
    public Vencimientos(JdbcTemplate jdbc, Operaciones operaciones) {
        this.jdbc = jdbc;
        this.operaciones = operaciones;
    }

    @Scheduled(fixedDelay = 5000)
    public void revisar() {
        var candidatas = jdbc.queryForList("""
                SELECT id_sesion, creada_por FROM sesion WHERE estado='ACTIVA' AND tipo <> 'LIBRE'
                """);
        for (var sesion : candidatas) {
            long id = ((Number) sesion.get("id_sesion")).longValue();
            long operador = ((Number) sesion.get("creada_por")).longValue();
            try {
                operaciones.vencer(id, operador);
            } catch (Exception e) {
                org.slf4j.LoggerFactory.getLogger(Vencimientos.class).warn("No se pudo revisar la sesión {}", id, e);
            }
        }
    }
}
