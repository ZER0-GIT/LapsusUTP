package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.CategoriaPC;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class CategoriaPCJdbcDAO implements CategoriaPCDAO {

    private static final String COLUMNAS = "id_categoria_pc, nombre, tarifa_hora, activa";

    private final Connection connection;

    public CategoriaPCJdbcDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "La conexión es obligatoria.");
    }

    @Override
    public long registrar(CategoriaPC categoria) throws SQLException {
        String sql = "INSERT INTO categoria_pc (nombre, tarifa_hora, activa) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignarDatos(statement, categoria);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el identificador de la categoría registrada.");
                }
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<CategoriaPC> buscarPorId(long idCategoriaPC) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM categoria_pc WHERE id_categoria_pc = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, idCategoriaPC);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<CategoriaPC> buscarPorNombre(String nombre) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM categoria_pc WHERE nombre = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nombre);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<CategoriaPC> listar() throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM categoria_pc ORDER BY id_categoria_pc";
        List<CategoriaPC> categorias = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                categorias.add(mapear(result));
            }
        }
        return categorias;
    }

    @Override
    public boolean actualizar(CategoriaPC categoria) throws SQLException {
        String sql = "UPDATE categoria_pc SET nombre = ?, tarifa_hora = ?, activa = ? WHERE id_categoria_pc = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            asignarDatos(statement, categoria);
            statement.setLong(4, Objects.requireNonNull(categoria.getIdCategoriaPC(), "Falta idCategoriaPC."));
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean desactivar(long idCategoriaPC) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE categoria_pc SET activa = FALSE WHERE id_categoria_pc = ?")) {
            statement.setLong(1, idCategoriaPC);
            return statement.executeUpdate() > 0;
        }
    }

    private void asignarDatos(PreparedStatement statement, CategoriaPC categoria) throws SQLException {
        statement.setString(1, categoria.getNombre());
        statement.setBigDecimal(2, categoria.getTarifaHora());
        statement.setBoolean(3, categoria.isActiva());
    }

    private CategoriaPC mapear(ResultSet result) throws SQLException {
        CategoriaPC categoria = new CategoriaPC();
        categoria.setIdCategoriaPC(result.getLong("id_categoria_pc"));
        categoria.setNombre(result.getString("nombre"));
        categoria.setTarifaHora(result.getBigDecimal("tarifa_hora"));
        categoria.setActiva(result.getBoolean("activa"));
        return categoria;
    }
}
