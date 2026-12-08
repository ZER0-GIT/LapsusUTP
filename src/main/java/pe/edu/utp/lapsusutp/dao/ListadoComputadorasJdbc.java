package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.config.DatabaseConnection;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.service.ListadoComputadorasService.Listado;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public final class ListadoComputadorasJdbc {
    public Listado consultar() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setReadOnly(true);
            Map<Long, CategoriaPC> categorias = new HashMap<>();
            for (CategoriaPC categoria : new CategoriaPCJdbcDAO(connection).listar()) {
                categorias.put(categoria.getIdCategoriaPC(), categoria);
            }
            return new Listado(new ComputadoraJdbcDAO(connection).listar(), categorias);
        } catch (SQLException exception) {
            throw new IllegalStateException("No se pudo consultar el listado de computadoras.", exception);
        }
    }
}
