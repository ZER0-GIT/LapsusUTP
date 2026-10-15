package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.Computadora;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ComputadoraJdbcDAO implements ComputadoraDAO {

    private static final String COLUMNAS = "id_computadora, id_categoria_pc, codigo, descripcion, habilitada";

    private final Connection connection;

    public ComputadoraJdbcDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "La conexión es obligatoria.");
    }

    @Override
    public long registrar(Computadora computadora) throws SQLException {
        String sql = """
                INSERT INTO computadora (id_categoria_pc, codigo, descripcion, habilitada)
                VALUES (?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignarDatos(statement, computadora);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el identificador de la computadora registrada.");
                }
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<Computadora> buscarPorId(long idComputadora) throws SQLException {
        return buscarPorId(idComputadora, false);
    }

    @Override
    public Optional<Computadora> buscarPorIdParaActualizar(long idComputadora) throws SQLException {
        if (connection.getAutoCommit()) {
            throw new SQLException("Se requiere una transacción explícita para bloquear la computadora.");
        }
        return buscarPorId(idComputadora, true);
    }

    private Optional<Computadora> buscarPorId(long idComputadora, boolean bloquear) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM computadora WHERE id_computadora = ?" + (bloquear ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, idComputadora);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Computadora> buscarPorCodigo(String codigo) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM computadora WHERE codigo = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, codigo);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Computadora> listar() throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM computadora ORDER BY id_computadora";
        List<Computadora> computadoras = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                computadoras.add(mapear(result));
            }
        }
        return computadoras;
    }

    @Override
    public boolean actualizar(Computadora computadora) throws SQLException {
        String sql = """
                UPDATE computadora SET id_categoria_pc = ?, codigo = ?, descripcion = ?, habilitada = ?
                WHERE id_computadora = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            asignarDatos(statement, computadora);
            statement.setLong(5, Objects.requireNonNull(computadora.getIdComputadora(), "Falta idComputadora."));
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean desactivar(long idComputadora) throws SQLException {
        return cambiarEstadoAdministrativo(idComputadora, false);
    }

    @Override
    public boolean cambiarEstadoAdministrativo(long idComputadora, boolean habilitada) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE computadora SET habilitada = ? WHERE id_computadora = ?")) {
            statement.setBoolean(1, habilitada);
            statement.setLong(2, idComputadora);
            return statement.executeUpdate() > 0;
        }
    }

    private void asignarDatos(PreparedStatement statement, Computadora computadora) throws SQLException {
        statement.setLong(1, Objects.requireNonNull(computadora.getIdCategoriaPC(), "Falta idCategoriaPC."));
        statement.setString(2, computadora.getCodigo());
        statement.setString(3, computadora.getDescripcion());
        statement.setBoolean(4, computadora.isHabilitada());
    }

    private Computadora mapear(ResultSet result) throws SQLException {
        Computadora computadora = new Computadora();
        computadora.setIdComputadora(result.getLong("id_computadora"));
        computadora.setIdCategoriaPC(result.getLong("id_categoria_pc"));
        computadora.setCodigo(result.getString("codigo"));
        computadora.setDescripcion(result.getString("descripcion"));
        computadora.setHabilitada(result.getBoolean("habilitada"));
        return computadora;
    }
}
