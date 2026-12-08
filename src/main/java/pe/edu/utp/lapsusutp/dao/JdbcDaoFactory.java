package pe.edu.utp.lapsusutp.dao;

import java.sql.Connection;
import java.util.Objects;

public final class JdbcDaoFactory {
    private final Connection connection;

    public JdbcDaoFactory(Connection connection) {
        this.connection = Objects.requireNonNull(connection);
    }

    public UsuarioDAO usuario() {
        return new UsuarioJdbcDAO(connection);
    }

    public CategoriaPCDAO categoria() {
        return new CategoriaPCJdbcDAO(connection);
    }

    public ComputadoraDAO computadora() {
        return new ComputadoraJdbcDAO(connection);
    }

    public SesionDAO sesion() {
        return new SesionJdbcDAO(connection);
    }
}
