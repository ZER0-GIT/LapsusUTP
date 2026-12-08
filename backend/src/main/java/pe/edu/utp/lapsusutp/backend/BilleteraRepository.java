package pe.edu.utp.lapsusutp.backend;

import java.math.BigDecimal;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class BilleteraRepository {
    private final JdbcTemplate jdbc;
    public BilleteraRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public List<Map<String, Object>> bloquearCliente(long id) {
        return jdbc.queryForList("SELECT saldo FROM usuario WHERE id_usuario = ? AND rol = 'CLIENTE' AND activo = TRUE FOR UPDATE", id);
    }
    public int sumarSaldo(long id, BigDecimal monto) {
        return jdbc.update("UPDATE usuario SET saldo = saldo + ? WHERE id_usuario = ?", monto, id);
    }
    public long registrarPago(long id, BigDecimal monto, BigDecimal bono, String metodo, Long promocion) {
        var key = new GeneratedKeyHolder();
        jdbc.update(c -> {
            var p = c.prepareStatement("INSERT INTO pago (id_usuario,id_promocion,tipo,monto,bonificacion,metodo) VALUES (?,?,'RECARGA',?,?,?)", Statement.RETURN_GENERATED_KEYS);
            p.setLong(1, id); p.setObject(2, promocion); p.setBigDecimal(3, monto); p.setBigDecimal(4, bono); p.setString(5, metodo);
            return p;
        }, key);
        return key.getKey().longValue();
    }
    public void registrarMovimiento(long usuario, long pago, String tipo, BigDecimal monto) {
        jdbc.update("INSERT INTO movimiento_saldo (id_usuario,id_pago,tipo,monto) VALUES (?,?,?,?)", usuario, pago, tipo, monto);
    }
}
