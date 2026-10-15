package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.Usuario;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface UsuarioDAO {

    long registrar(Usuario usuario) throws SQLException;

    Optional<Usuario> buscarPorId(long idUsuario) throws SQLException;

    List<Usuario> listar() throws SQLException;

    boolean actualizar(Usuario usuario) throws SQLException;

    boolean desactivar(long idUsuario) throws SQLException;
}
