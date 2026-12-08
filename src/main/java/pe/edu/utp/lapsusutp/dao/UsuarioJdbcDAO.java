package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class UsuarioJdbcDAO implements UsuarioDAO {

    private static final String COLUMNAS = """
            id_usuario, nombres, apellidos, correo, contrasena_hash,
            rol, saldo, activo, creado_en
            """;

    private final Connection connection;

    public UsuarioJdbcDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "La conexión es obligatoria.");
    }

    @Override
    public long registrar(Usuario usuario) throws SQLException {
        String sql = """
                INSERT INTO usuario (nombres, apellidos, correo, contrasena_hash, rol, saldo, activo)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignarDatos(statement, usuario);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se obtuvo el identificador del usuario registrado.");
                }
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<Usuario> buscarPorId(long idUsuario) throws SQLException {
        return buscarPorId(idUsuario, false);
    }

    @Override
    public Optional<Usuario> buscarPorIdParaActualizar(long idUsuario) throws SQLException {
        if (connection.getAutoCommit()) {
            throw new SQLException("Se requiere una transacción explícita para bloquear el usuario.");
        }
        return buscarPorId(idUsuario, true);
    }

    private Optional<Usuario> buscarPorId(long idUsuario, boolean bloquear) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM usuario WHERE id_usuario = ?" + (bloquear ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Usuario> buscarPorCorreo(String correo) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM usuario WHERE correo = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, correo);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Usuario> listar() throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM usuario ORDER BY id_usuario";
        List<Usuario> usuarios = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                usuarios.add(mapear(result));
            }
        }
        return usuarios;
    }

    @Override
    public boolean actualizar(Usuario usuario) throws SQLException {
        String sql = """
                UPDATE usuario SET nombres = ?, apellidos = ?, correo = ?, rol = ?
                WHERE id_usuario = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, usuario.getNombres());
            statement.setString(2, usuario.getApellidos());
            statement.setString(3, usuario.getCorreo());
            statement.setString(4, usuario.getRol());
            statement.setLong(5, Objects.requireNonNull(usuario.getIdUsuario(), "Falta idUsuario."));
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean actualizarContrasena(long idUsuario, String contrasenaHash) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE usuario SET contrasena_hash = ? WHERE id_usuario = ?")) {
            statement.setString(1, contrasenaHash);
            statement.setLong(2, idUsuario);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean desactivar(long idUsuario) throws SQLException {
        return cambiarEstado(idUsuario, false);
    }

    public boolean cambiarEstado(long idUsuario, boolean activo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE usuario SET activo = ? WHERE id_usuario = ?")) {
            statement.setBoolean(1, activo);
            statement.setLong(2, idUsuario);
            return statement.executeUpdate() > 0;
        }
    }

    private void asignarDatos(PreparedStatement statement, Usuario usuario) throws SQLException {
        statement.setString(1, usuario.getNombres());
        statement.setString(2, usuario.getApellidos());
        statement.setString(3, usuario.getCorreo());
        statement.setString(4, usuario.getContrasenaHash());
        statement.setString(5, usuario.getRol());
        statement.setBigDecimal(6, usuario.getSaldo());
        statement.setBoolean(7, usuario.isActivo());
    }

    private Usuario mapear(ResultSet result) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(result.getLong("id_usuario"));
        usuario.setNombres(result.getString("nombres"));
        usuario.setApellidos(result.getString("apellidos"));
        usuario.setCorreo(result.getString("correo"));
        usuario.setContrasenaHash(result.getString("contrasena_hash"));
        usuario.setRol(result.getString("rol"));
        usuario.setSaldo(result.getBigDecimal("saldo"));
        usuario.setActivo(result.getBoolean("activo"));
        usuario.setCreadoEn(result.getObject("creado_en", LocalDateTime.class));
        return usuario;
    }
}
