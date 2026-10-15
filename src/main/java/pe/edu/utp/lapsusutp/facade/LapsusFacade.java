package pe.edu.utp.lapsusutp.facade;

import pe.edu.utp.lapsusutp.dao.CategoriaPCJdbcDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraJdbcDAO;
import pe.edu.utp.lapsusutp.dao.UsuarioJdbcDAO;
import pe.edu.utp.lapsusutp.dao.SesionJdbcDAO;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.dto.SesionDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;
import pe.edu.utp.lapsusutp.service.CategoriaPCService;
import pe.edu.utp.lapsusutp.service.ComputadoraService;
import pe.edu.utp.lapsusutp.service.UsuarioService;
import pe.edu.utp.lapsusutp.service.SesionService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

public final class LapsusFacade {

    private final UsuarioService usuarioService;
    private final CategoriaPCService categoriaService;
    private final ComputadoraService computadoraService;
    private final SesionService sesionService;

    public LapsusFacade(Connection connection) {
        this(connection, Clock.systemUTC());
    }

    public LapsusFacade(Connection connection, Clock clock) {
        CategoriaPCJdbcDAO categoriaDAO = new CategoriaPCJdbcDAO(connection);
        UsuarioJdbcDAO usuarioDAO = new UsuarioJdbcDAO(connection);
        ComputadoraJdbcDAO computadoraDAO = new ComputadoraJdbcDAO(connection);
        usuarioService = new UsuarioService(usuarioDAO);
        categoriaService = new CategoriaPCService(categoriaDAO);
        computadoraService = new ComputadoraService(computadoraDAO, categoriaDAO);
        sesionService = new SesionService(new SesionJdbcDAO(connection), usuarioDAO, computadoraDAO, categoriaDAO, clock);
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

    public SesionDTO iniciarSesionLibre(long idComputadora, Long idCliente, long idOperador) throws SQLException {
        return sesionService.iniciarLibre(idComputadora, idCliente, idOperador);
    }

    public SesionDTO iniciarSesionProgramada(long idComputadora, Long idCliente, long idOperador,
                                             Duration duracion) throws SQLException {
        return sesionService.iniciarProgramada(idComputadora, idCliente, idOperador, duracion);
    }

    public SesionDTO iniciarSesionCuenta(long idComputadora, long idCliente, long idOperador) throws SQLException {
        return sesionService.iniciarCuenta(idComputadora, idCliente, idOperador);
    }

    public SesionDTO consultarSesion(long idSesion) throws SQLException {
        return sesionService.consultarPorId(idSesion);
    }

    public Optional<SesionDTO> consultarSesionActivaPorComputadora(long idComputadora) throws SQLException {
        return sesionService.consultarActivaPorComputadora(idComputadora);
    }

    public Duration consultarTiempoEfectivo(long idSesion) throws SQLException {
        return sesionService.consultarTiempoEfectivo(idSesion);
    }

    public Duration consultarTiempoRestanteProgramada(long idSesion) throws SQLException {
        return sesionService.consultarTiempoRestanteProgramada(idSesion);
    }

    public Duration consultarTiempoEquivalenteSaldo(long idSesion) throws SQLException {
        return sesionService.consultarTiempoEquivalenteSaldo(idSesion);
    }

    public boolean debeFinalizarSesionAutomaticamente(long idSesion) throws SQLException {
        return sesionService.debeFinalizarAutomaticamente(idSesion);
    }

    public SesionDTO pausarSesion(long idSesion, long idOperador) throws SQLException {
        return sesionService.pausar(idSesion, idOperador);
    }

    public SesionDTO reanudarSesion(long idSesion, long idOperador) throws SQLException {
        return sesionService.reanudar(idSesion, idOperador);
    }

    public SesionDTO finalizarSesion(long idSesion, long idOperador) throws SQLException {
        return sesionService.finalizar(idSesion, idOperador);
    }
}
