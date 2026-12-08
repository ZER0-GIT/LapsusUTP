package pe.edu.utp.lapsusutp.backend;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BilleteraIT {
    @Autowired BilleteraService service;
    @Autowired JdbcTemplate jdbc;
    @Test void registraPagoYMovimientosEnUnaTransaccion() {
        long cliente = jdbc.queryForObject("SELECT id_usuario FROM usuario WHERE correo = ?", Long.class, "ana@ejemplo.utp");
        jdbc.update("UPDATE usuario SET activo = TRUE WHERE id_usuario = ?", cliente);
        BigDecimal anterior = jdbc.queryForObject("SELECT saldo FROM usuario WHERE id_usuario = ?", BigDecimal.class, cliente);
        long pago = service.recargar(new BilleteraService.Recarga(cliente, new BigDecimal("10.00"), "EFECTIVO", 1L));
        BigDecimal saldo = jdbc.queryForObject("SELECT saldo FROM usuario WHERE id_usuario = ?", BigDecimal.class, cliente);
        assertEquals(0, anterior.add(new BigDecimal("12.00")).compareTo(saldo));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM movimiento_saldo WHERE id_pago = ?", Integer.class, pago));
    }
}
