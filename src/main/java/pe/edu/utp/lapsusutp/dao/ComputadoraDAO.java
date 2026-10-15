package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.Computadora;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ComputadoraDAO {

    long registrar(Computadora computadora) throws SQLException;

    Optional<Computadora> buscarPorId(long idComputadora) throws SQLException;

    Optional<Computadora> buscarPorIdParaActualizar(long idComputadora) throws SQLException;

    Optional<Computadora> buscarPorCodigo(String codigo) throws SQLException;

    List<Computadora> listar() throws SQLException;

    boolean actualizar(Computadora computadora) throws SQLException;

    boolean desactivar(long idComputadora) throws SQLException;

    boolean cambiarEstadoAdministrativo(long idComputadora, boolean habilitada) throws SQLException;
}
