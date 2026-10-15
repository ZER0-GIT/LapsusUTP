package pe.edu.utp.lapsusutp.facade;

import pe.edu.utp.lapsusutp.dao.CategoriaPCJdbcDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraJdbcDAO;
import pe.edu.utp.lapsusutp.dao.UsuarioJdbcDAO;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;
import pe.edu.utp.lapsusutp.service.CategoriaPCService;
import pe.edu.utp.lapsusutp.service.ComputadoraService;
import pe.edu.utp.lapsusutp.service.UsuarioService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class LapsusFacade {

    private final UsuarioService usuarioService;
    private final CategoriaPCService categoriaService;
    private final ComputadoraService computadoraService;

    public LapsusFacade(Connection connection) {
        CategoriaPCJdbcDAO categoriaDAO = new CategoriaPCJdbcDAO(connection);
        usuarioService = new UsuarioService(new UsuarioJdbcDAO(connection));
        categoriaService = new CategoriaPCService(categoriaDAO);
        computadoraService = new ComputadoraService(new ComputadoraJdbcDAO(connection), categoriaDAO);
    }

    public long registrarUsuario(UsuarioDatosDTO datos, char[] contrasena) throws SQLException {
        return usuarioService.registrar(datos, contrasena);
    }

    public Optional<UsuarioDTO> buscarUsuarioPorId(long idUsuario) throws SQLException {
        return usuarioService.buscarPorId(idUsuario);
    }

    public List<UsuarioDTO> listarUsuarios() throws SQLException {
        return usuarioService.listar();
    }

    public boolean actualizarUsuario(long idUsuario, UsuarioDatosDTO datos) throws SQLException {
        return usuarioService.actualizar(idUsuario, datos);
    }

    public boolean cambiarContrasenaUsuario(long idUsuario, char[] contrasena) throws SQLException {
        return usuarioService.cambiarContrasena(idUsuario, contrasena);
    }

    public boolean desactivarUsuario(long idUsuario) throws SQLException {
        return usuarioService.desactivar(idUsuario);
    }

    public long registrarCategoriaPC(CategoriaPCDatosDTO datos) throws SQLException {
        return categoriaService.registrar(datos);
    }

    public Optional<CategoriaPC> buscarCategoriaPCPorId(long idCategoriaPC) throws SQLException {
        return categoriaService.buscarPorId(idCategoriaPC);
    }

    public List<CategoriaPC> listarCategoriasPC() throws SQLException {
        return categoriaService.listar();
    }

    public boolean actualizarCategoriaPC(long idCategoriaPC, CategoriaPCDatosDTO datos) throws SQLException {
        return categoriaService.actualizar(idCategoriaPC, datos);
    }

    public boolean desactivarCategoriaPC(long idCategoriaPC) throws SQLException {
        return categoriaService.desactivar(idCategoriaPC);
    }

    public long registrarComputadora(ComputadoraDatosDTO datos) throws SQLException {
        return computadoraService.registrar(datos);
    }

    public Optional<Computadora> buscarComputadoraPorId(long idComputadora) throws SQLException {
        return computadoraService.buscarPorId(idComputadora);
    }

    public List<Computadora> listarComputadoras() throws SQLException {
        return computadoraService.listar();
    }

    public boolean actualizarComputadora(long idComputadora, ComputadoraDatosDTO datos) throws SQLException {
        return computadoraService.actualizar(idComputadora, datos);
    }

    public boolean cambiarEstadoComputadora(long idComputadora, boolean habilitada) throws SQLException {
        return computadoraService.cambiarEstadoAdministrativo(idComputadora, habilitada);
    }

    public boolean desactivarComputadora(long idComputadora) throws SQLException {
        return computadoraService.desactivar(idComputadora);
    }
}
