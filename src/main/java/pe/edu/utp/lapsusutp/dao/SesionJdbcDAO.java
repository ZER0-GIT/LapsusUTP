package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.EstadoSesion;
import pe.edu.utp.lapsusutp.model.Sesion;
import pe.edu.utp.lapsusutp.model.TipoSesion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class SesionJdbcDAO implements SesionDAO {

    private static final String COLUMNAS = """
            id_sesion, id_cliente, rol_cliente, id_computadora, creada_por, tipo, estado,
            tarifa_hora_aplicada, segundos_programados, monto_programado, segundos_efectivos,
            consumo_acumulado, monto_cobrado, iniciada_en, inicio_tramo_en, pausada_en,
            pausada_por, rol_personal_pausa, finalizada_en
            """;

    private final Connection connection;

    public SesionJdbcDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection);
    }

    @Override
    public long registrar(Sesion sesion) throws SQLException {
        exigirTransaccion();
        String sql = """
                INSERT INTO sesion (id_cliente, rol_cliente, id_computadora, creada_por, tipo, estado,
                    tarifa_hora_aplicada, segundos_programados, monto_programado, segundos_efectivos,
                    consumo_acumulado, monto_cobrado, iniciada_en, inicio_tramo_en, pausada_en,
                    pausada_por, rol_personal_pausa, finalizada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setObject(1, sesion.getIdCliente(), Types.BIGINT);
            statement.setString(2, sesion.getRolCliente());
            statement.setLong(3, sesion.getIdComputadora());
            statement.setLong(4, sesion.getCreadaPor());
            statement.setString(5, sesion.getTipo().name());
            statement.setString(6, sesion.getEstado().name());
            statement.setBigDecimal(7, sesion.getTarifaHoraAplicada());
            statement.setObject(8, sesion.getSegundosProgramados(), Types.BIGINT);
            statement.setBigDecimal(9, sesion.getMontoProgramado());
            statement.setLong(10, sesion.getSegundosEfectivos());
            statement.setBigDecimal(11, sesion.getConsumoAcumulado());
            statement.setBigDecimal(12, sesion.getMontoCobrado());
            statement.setObject(13, sesion.getIniciadaEn(), Types.TIMESTAMP);
            statement.setObject(14, sesion.getInicioTramoEn(), Types.TIMESTAMP);
            statement.setObject(15, sesion.getPausadaEn(), Types.TIMESTAMP);
            statement.setObject(16, sesion.getPausadaPor(), Types.BIGINT);
            statement.setString(17, sesion.getRolPersonalPausa());
            statement.setObject(18, sesion.getFinalizadaEn(), Types.TIMESTAMP);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el identificador de la sesión.");
                }
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<Sesion> buscarPorId(long idSesion) throws SQLException {
        return buscarUna("id_sesion", idSesion, false);
    }

    @Override
    public Optional<Sesion> buscarPorIdParaActualizar(long idSesion) throws SQLException {
        exigirTransaccion();
        return buscarUna("id_sesion", idSesion, true);
    }

    @Override
    public Optional<Sesion> buscarVigentePorComputadora(long idComputadora) throws SQLException {
        return buscarUna("computadora_vigente", idComputadora, false);
    }

    @Override
    public Optional<Sesion> buscarVigentePorCliente(long idCliente) throws SQLException {
        return buscarUna("cliente_vigente", idCliente, false);
    }

    private Optional<Sesion> buscarUna(String columna, long id, boolean bloquear) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM sesion WHERE " + columna + " = ?" + (bloquear ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Sesion> listarCuentaPendientePorClienteParaActualizar(long idCliente) throws SQLException {
        exigirTransaccion();
        String sql = "SELECT " + COLUMNAS + """
                 FROM sesion WHERE id_cliente = ? AND tipo = 'CUENTA'
                    AND consumo_acumulado > monto_cobrado ORDER BY id_sesion FOR UPDATE
                """;
        List<Sesion> sesiones = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, idCliente);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    sesiones.add(mapear(result));
                }
            }
        }
        return sesiones;
    }

    @Override
    public boolean actualizarControl(Sesion sesion) throws SQLException {
        exigirTransaccion();
        String sql = """
                UPDATE sesion SET estado = ?, segundos_efectivos = ?, consumo_acumulado = ?,
                    inicio_tramo_en = ?, pausada_en = ?, pausada_por = ?, rol_personal_pausa = ?, finalizada_en = ?
                WHERE id_sesion = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sesion.getEstado().name());
            statement.setLong(2, sesion.getSegundosEfectivos());
            statement.setBigDecimal(3, sesion.getConsumoAcumulado());
            statement.setObject(4, sesion.getInicioTramoEn(), Types.TIMESTAMP);
            statement.setObject(5, sesion.getPausadaEn(), Types.TIMESTAMP);
            statement.setObject(6, sesion.getPausadaPor(), Types.BIGINT);
            statement.setString(7, sesion.getRolPersonalPausa());
            statement.setObject(8, sesion.getFinalizadaEn(), Types.TIMESTAMP);
            statement.setLong(9, sesion.getIdSesion());
            return statement.executeUpdate() > 0;
        }
    }

    private void exigirTransaccion() throws SQLException {
        if (connection.getAutoCommit()) {
            throw new SQLException("El control de sesiones requiere setAutoCommit(false).");
        }
    }

    private Sesion mapear(ResultSet result) throws SQLException {
        Sesion sesion = new Sesion();
        sesion.setIdSesion(result.getLong("id_sesion"));
        sesion.setIdCliente(result.getObject("id_cliente", Long.class));
        sesion.setRolCliente(result.getString("rol_cliente"));
        sesion.setIdComputadora(result.getLong("id_computadora"));
        sesion.setCreadaPor(result.getLong("creada_por"));
        sesion.setTipo(TipoSesion.valueOf(result.getString("tipo")));
        sesion.setEstado(EstadoSesion.valueOf(result.getString("estado")));
        sesion.setTarifaHoraAplicada(result.getBigDecimal("tarifa_hora_aplicada"));
        sesion.setSegundosProgramados(result.getObject("segundos_programados", Long.class));
        sesion.setMontoProgramado(result.getBigDecimal("monto_programado"));
        sesion.setSegundosEfectivos(result.getLong("segundos_efectivos"));
        sesion.setConsumoAcumulado(result.getBigDecimal("consumo_acumulado"));
        sesion.setMontoCobrado(result.getBigDecimal("monto_cobrado"));
        sesion.setIniciadaEn(result.getObject("iniciada_en", LocalDateTime.class));
        sesion.setInicioTramoEn(result.getObject("inicio_tramo_en", LocalDateTime.class));
        sesion.setPausadaEn(result.getObject("pausada_en", LocalDateTime.class));
        sesion.setPausadaPor(result.getObject("pausada_por", Long.class));
        sesion.setRolPersonalPausa(result.getString("rol_personal_pausa"));
        sesion.setFinalizadaEn(result.getObject("finalizada_en", LocalDateTime.class));
        return sesion;
    }
}
