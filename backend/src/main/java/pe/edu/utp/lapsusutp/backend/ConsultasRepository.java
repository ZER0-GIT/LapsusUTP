package pe.edu.utp.lapsusutp.backend;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ConsultasRepository {
    private final JdbcTemplate jdbc;
    public ConsultasRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Map<String,Object>> pagos(Long cliente) {
        return jdbc.queryForList("""
                SELECT id_pago,id_usuario,id_sesion,tipo,monto,metodo,bonificacion,fecha_pago
                FROM pago WHERE (? IS NULL OR id_usuario=?) ORDER BY id_pago DESC LIMIT 100
                """, cliente, cliente);
    }

    public java.util.Optional<java.math.BigDecimal> saldoCliente(long id) {
        return jdbc.queryForList("SELECT saldo FROM usuario WHERE id_usuario=? AND rol='CLIENTE' AND activo",
                java.math.BigDecimal.class, id).stream().findFirst();
    }

    public Map<String,Object> billetera(long cliente) {
        return Map.of("saldo", jdbc.queryForObject("SELECT saldo FROM usuario WHERE id_usuario=?", java.math.BigDecimal.class, cliente),
                "movimientos", jdbc.queryForList("""
                    SELECT tipo,monto,fecha FROM movimiento_saldo WHERE id_usuario=?
                    ORDER BY id_movimiento DESC LIMIT 100
                    """, cliente));
    }

    public List<Map<String,Object>> ingresos(LocalDate desde, LocalDate hasta) {
        return jdbc.queryForList("""
                SELECT DATE(fecha_pago) fecha, tipo, SUM(monto) ingreso
                FROM pago WHERE metodo <> 'BILLETERA' AND fecha_pago >= ? AND fecha_pago < ?
                GROUP BY DATE(fecha_pago),tipo ORDER BY fecha DESC
                """, desde, hasta.plusDays(1));
    }

    public List<Map<String,Object>> avisos(Long cliente) {
        return jdbc.queryForList("""
                SELECT id_notificacion,id_usuario,id_sesion,tipo,mensaje,estado,leida,fecha
                FROM notificacion WHERE (? IS NULL OR id_usuario=?) ORDER BY id_notificacion DESC LIMIT 100
                """, cliente, cliente);
    }
}
