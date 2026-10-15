package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.CategoriaPC;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface CategoriaPCDAO {

    long registrar(CategoriaPC categoria) throws SQLException;

    Optional<CategoriaPC> buscarPorId(long idCategoriaPC) throws SQLException;

    Optional<CategoriaPC> buscarPorNombre(String nombre) throws SQLException;

    List<CategoriaPC> listar() throws SQLException;

    boolean actualizar(CategoriaPC categoria) throws SQLException;

    boolean desactivar(long idCategoriaPC) throws SQLException;
}
