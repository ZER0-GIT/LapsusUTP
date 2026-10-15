package pe.edu.utp.lapsusutp.dao;

import pe.edu.utp.lapsusutp.model.Sesion;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface SesionDAO {

    long registrar(Sesion sesion) throws SQLException;

    Optional<Sesion> buscarPorId(long idSesion) throws SQLException;

    Optional<Sesion> buscarPorIdParaActualizar(long idSesion) throws SQLException;

    Optional<Sesion> buscarVigentePorComputadora(long idComputadora) throws SQLException;

    Optional<Sesion> buscarVigentePorCliente(long idCliente) throws SQLException;

    List<Sesion> listarCuentaPendientePorClienteParaActualizar(long idCliente) throws SQLException;

    boolean actualizarControl(Sesion sesion) throws SQLException;
}
