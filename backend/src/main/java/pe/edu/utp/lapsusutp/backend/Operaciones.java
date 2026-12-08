package pe.edu.utp.lapsusutp.backend;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.lapsusutp.dto.SesionDTO;
import pe.edu.utp.lapsusutp.facade.LapsusFacade;
import pe.edu.utp.lapsusutp.service.ValidacionException;

@Service
@Transactional(rollbackFor = SQLException.class)
public class Operaciones {
    private final JdbcTemplate jdbc;
    private final DataSource source;

    public Operaciones(JdbcTemplate jdbc, DataSource source) {
        this.jdbc = jdbc;
        this.source = source;
    }

    public record Inicio(long idComputadora, Long idCliente, String tipo, long minutos, String metodo) {}

    public SesionDTO iniciar(Inicio datos, long operador) throws SQLException {
        var connection = DataSourceUtils.getConnection(source);
        try {
            var facade = new LapsusFacade(connection);
            return switch (datos.tipo() == null ? "" : datos.tipo()) {
                case "LIBRE" -> facade.iniciarSesionLibre(datos.idComputadora(), datos.idCliente(), operador);
                case "CUENTA" -> {
                    if (datos.idCliente() == null) throw new ValidacionException("Selecciona un cliente.");
                    yield facade.iniciarSesionCuenta(datos.idComputadora(), datos.idCliente(), operador);
                }
                case "PROGRAMADA" -> {
                    if (datos.minutos() < 1 || datos.minutos() > 1440) throw new ValidacionException("Duración inválida.");
                    var sesion = facade.iniciarSesionProgramada(datos.idComputadora(), datos.idCliente(), operador, Duration.ofMinutes(datos.minutos()));
                    cobrar(sesion, sesion.montoEstimado(), datos.metodo());
                    yield facade.consultarSesion(sesion.idSesion());
                }
                default -> throw new ValidacionException("Modalidad inválida.");
            };
        } finally {
            DataSourceUtils.releaseConnection(connection, source);
        }
    }

    public SesionDTO controlar(long id, long operador, String accion, String metodo) throws SQLException {
        var connection = DataSourceUtils.getConnection(source);
        try {
            var facade = new LapsusFacade(connection);
            var sesion = switch (accion) {
                case "pausar" -> facade.pausarSesion(id, operador);
                case "reanudar" -> facade.reanudarSesion(id, operador);
                case "finalizar" -> facade.finalizarSesion(id, operador);
                default -> throw new ValidacionException("Acción inválida.");
            };
            if (sesion.finalizadaEn() != null && sesion.montoCobrado().signum() == 0) {
                if (sesion.tipo().name().equals("CUENTA")) cobrar(sesion, sesion.montoEstimado(), "BILLETERA");
                if (sesion.tipo().name().equals("LIBRE")) cobrar(sesion, sesion.montoEstimado(), metodo);
            }
            return facade.consultarSesion(id);
        } finally {
            DataSourceUtils.releaseConnection(connection, source);
        }
    }

    private void cobrar(SesionDTO sesion, BigDecimal importe, String metodo) {
        if (importe.signum() == 0) return;
        if (!List.of("EFECTIVO", "TRANSFERENCIA", "BILLETERA").contains(metodo == null ? "" : metodo))
            throw new ValidacionException("Selecciona el método de pago.");
        boolean billetera = "BILLETERA".equals(metodo);
        if (billetera && (sesion.idCliente() == null || jdbc.update(
                "UPDATE usuario SET saldo = saldo - ? WHERE id_usuario = ? AND saldo >= ?",
                importe, sesion.idCliente(), importe) != 1)) throw new ValidacionException("Saldo insuficiente.");
        jdbc.update("INSERT INTO pago (id_sesion,id_usuario,tipo,monto,metodo) VALUES (?,?,'SESION',?,?)",
                sesion.idSesion(), sesion.idCliente(), importe, metodo);
        if (billetera) jdbc.update("""
                INSERT INTO movimiento_saldo (id_usuario,id_sesion,id_pago,tipo,monto)
                VALUES (?,?,LAST_INSERT_ID(),'CONSUMO',?)
                """, sesion.idCliente(), sesion.idSesion(), importe);
        jdbc.update("UPDATE sesion SET monto_cobrado = ? WHERE id_sesion = ?", importe, sesion.idSesion());
    }

    public List<SesionDTO> listar(Long cliente) throws SQLException {
        var ids = cliente == null
                ? jdbc.queryForList("SELECT id_sesion FROM sesion ORDER BY id_sesion DESC LIMIT 100", Long.class)
                : jdbc.queryForList("SELECT id_sesion FROM sesion WHERE id_cliente=? ORDER BY id_sesion DESC LIMIT 100", Long.class, cliente);
        var connection = DataSourceUtils.getConnection(source);
        try {
            var facade = new LapsusFacade(connection);
            var sesiones = new java.util.ArrayList<SesionDTO>();
            for (long id : ids) sesiones.add(facade.consultarSesion(id));
            return sesiones;
        } finally {
            DataSourceUtils.releaseConnection(connection, source);
        }
    }

    public void vencer(long id, long operador) throws SQLException {
        var connection = DataSourceUtils.getConnection(source);
        try {
            if (new LapsusFacade(connection).debeFinalizarSesionAutomaticamente(id)) {
                var cerrada = controlar(id, operador, "finalizar", null);
                if (cerrada.idCliente() != null) {
                    jdbc.update("INSERT INTO notificacion(id_usuario,id_sesion,tipo,mensaje) VALUES (?, ?, 'AVISO', ?)",
                            cerrada.idCliente(), id, "La sesión terminó al llegar a su límite.");
                }
            }
        } finally {
            DataSourceUtils.releaseConnection(connection, source);
        }
    }

    public SesionDTO transferir(long id, long destino, long operador) throws SQLException {
        var connection = DataSourceUtils.getConnection(source);
        try {
            var facade = new LapsusFacade(connection);
            var sesion = facade.consultarSesion(id);
            if (sesion.finalizadaEn() != null || sesion.idComputadora() == destino)
                throw new ValidacionException("Selecciona otra computadora para una sesión vigente.");
            var tarifas = jdbc.queryForList("""
                    SELECT cat.tarifa_hora FROM computadora pc JOIN categoria_pc cat USING(id_categoria_pc)
                    WHERE pc.id_computadora=? AND pc.habilitada AND cat.activa FOR UPDATE
                    """, BigDecimal.class, destino);
            if (tarifas.isEmpty()) throw new ValidacionException("Computadora no disponible.");
            var tarifa = tarifas.getFirst();
            if (sesion.tipo().name().equals("PROGRAMADA") && tarifa.compareTo(sesion.tarifaHoraAplicada()) != 0)
                throw new ValidacionException("La sesión programada requiere la misma tarifa.");
            if (sesion.debeFinalizarAutomaticamente()) throw new ValidacionException("La sesión ya venció.");
            if (!jdbc.queryForList("SELECT id_sesion FROM sesion WHERE computadora_vigente=?", Long.class, destino).isEmpty())
                throw new ValidacionException("La computadora está ocupada.");
            jdbc.update("""
                    UPDATE sesion SET id_computadora=?, tarifa_hora_aplicada=?, segundos_efectivos=?,
                    consumo_acumulado=?, inicio_tramo_en=IF(estado='ACTIVA',UTC_TIMESTAMP(),NULL) WHERE id_sesion=?
                    """, destino, tarifa, sesion.segundosEfectivos(), sesion.consumoAcumulado(), id);
            jdbc.update("INSERT INTO transferencia(id_sesion,id_origen,id_destino,id_operador) VALUES (?,?,?,?)",
                    id, sesion.idComputadora(), destino, operador);
            return facade.consultarSesion(id);
        } finally {
            DataSourceUtils.releaseConnection(connection, source);
        }
    }
}
