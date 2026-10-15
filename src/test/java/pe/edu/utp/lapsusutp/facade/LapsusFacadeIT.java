package pe.edu.utp.lapsusutp.facade;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.utp.lapsusutp.config.DatabaseConnection;
import pe.edu.utp.lapsusutp.dao.CategoriaPCJdbcDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraJdbcDAO;
import pe.edu.utp.lapsusutp.dao.UsuarioJdbcDAO;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.model.Usuario;
import pe.edu.utp.lapsusutp.service.ValidacionException;
import pe.edu.utp.lapsusutp.util.PasswordHasher;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LapsusFacadeIT {

    private Connection connection;
    private LapsusFacade facade;

    @BeforeEach
    void abrirConexion() throws SQLException {
        connection = DatabaseConnection.getConnection();
        connection.setAutoCommit(false);
        facade = new LapsusFacade(connection);
    }

    @AfterEach
    void revertirYCerrarConexion() throws SQLException {
        if (connection != null) {
            try (Connection connectionToClose = connection) {
                connectionToClose.rollback();
            }
        }
    }

    @Test
    void registraConsultaListaActualizaYDesactivaUsuario() throws SQLException {
        UsuarioDatosDTO datos = usuarioDatos();
        long id = facade.registrarUsuario(datos, contrasena());
        Usuario persistido = new UsuarioJdbcDAO(connection).buscarPorId(id).orElseThrow();
        assertEquals(new BigDecimal("0.00"), persistido.getSaldo());
        assertTrue(PasswordHasher.verificar(contrasena(), persistido.getContrasenaHash()));
        assertEquals(datos.username(), facade.buscarUsuarioPorId(id).orElseThrow().username());
        assertTrue(facade.listarUsuarios().stream().anyMatch(item -> item.idUsuario().equals(id)));

        UsuarioDatosDTO actualizados = new UsuarioDatosDTO("Ana", "D'Ávila", datos.username(), "CLIENTE");
        assertTrue(facade.actualizarUsuario(id, actualizados));
        assertEquals("Ana", facade.buscarUsuarioPorId(id).orElseThrow().nombres());
        assertTrue(facade.desactivarUsuario(id));
        assertFalse(facade.buscarUsuarioPorId(id).orElseThrow().activo());
    }

    @Test
    void actualizacionGeneralConservaSaldoHashYEstado() throws SQLException {
        UsuarioJdbcDAO dao = new UsuarioJdbcDAO(connection);
        Usuario fixture = new Usuario();
        fixture.setNombres("Usuario");
        fixture.setApellidos("Prueba");
        fixture.setCorreo(usuarioDatos().username());
        fixture.setContrasenaHash(PasswordHasher.hash(contrasena()));
        fixture.setSaldo(new BigDecimal("17.25"));
        fixture.setActivo(false);
        long id = dao.registrar(fixture);

        Usuario manipulados = dao.buscarPorId(id).orElseThrow();
        manipulados.setSaldo(new BigDecimal("999.99"));
        manipulados.setContrasenaHash("no-debe-persistirse");
        manipulados.setActivo(true);
        assertTrue(dao.actualizar(manipulados));
        assertTrue(facade.actualizarUsuario(id,
                new UsuarioDatosDTO("Nombre actualizado", "Apellido", fixture.getCorreo(), "CLIENTE")));

        Usuario resultado = dao.buscarPorId(id).orElseThrow();
        assertEquals(new BigDecimal("17.25"), resultado.getSaldo());
        assertEquals(fixture.getContrasenaHash(), resultado.getContrasenaHash());
        assertFalse(resultado.isActivo());
    }

    @Test
    void cambiaContrasenaMedianteHashSinAfectarElPerfil() throws SQLException {
        UsuarioDatosDTO datos = usuarioDatos();
        long id = facade.registrarUsuario(datos, contrasena());
        char[] nueva = "Otra contraseña de prueba".toCharArray();
        assertTrue(facade.cambiarContrasenaUsuario(id, nueva));
        Usuario usuario = new UsuarioJdbcDAO(connection).buscarPorId(id).orElseThrow();
        assertTrue(PasswordHasher.verificar(nueva, usuario.getContrasenaHash()));
        assertFalse(PasswordHasher.verificar(contrasena(), usuario.getContrasenaHash()));
        assertEquals(datos.username(), usuario.getCorreo());
        assertEquals(new BigDecimal("0.00"), usuario.getSaldo());
    }

    @Test
    void creaConsultaListaActualizaYDesactivaCategoria() throws SQLException {
        CategoriaPCDatosDTO datos = categoriaDatos();
        long id = facade.registrarCategoriaPC(datos);
        assertEquals(new BigDecimal("4.50"), facade.buscarCategoriaPCPorId(id).orElseThrow().getTarifaHora());
        assertTrue(facade.listarCategoriasPC().stream().anyMatch(item -> item.getIdCategoriaPC().equals(id)));
        assertThrows(ValidacionException.class,
                () -> facade.actualizarCategoriaPC(id, new CategoriaPCDatosDTO(datos.nombre(), BigDecimal.ZERO)));
        assertTrue(facade.actualizarCategoriaPC(id, new CategoriaPCDatosDTO(datos.nombre(), new BigDecimal("6.75"))));
        assertEquals(new BigDecimal("6.75"), facade.buscarCategoriaPCPorId(id).orElseThrow().getTarifaHora());
        assertTrue(facade.desactivarCategoriaPC(id));
        assertTrue(facade.actualizarCategoriaPC(id, datos));
        assertFalse(facade.buscarCategoriaPCPorId(id).orElseThrow().isActiva());
    }

    @Test
    void registraActualizaYCambiaEstadoDeComputadora() throws SQLException {
        long categoria = facade.registrarCategoriaPC(categoriaDatos());
        String codigo = codigoUnico();
        long id = facade.registrarComputadora(new ComputadoraDatosDTO(categoria, " " + codigo.toLowerCase(Locale.ROOT) + " ", null));
        assertEquals(codigo, facade.buscarComputadoraPorId(id).orElseThrow().getCodigo());
        assertTrue(facade.listarComputadoras().stream().anyMatch(item -> item.getIdComputadora().equals(id)));
        long otraCategoria = facade.registrarCategoriaPC(categoriaDatos());
        assertTrue(facade.actualizarComputadora(id, new ComputadoraDatosDTO(otraCategoria, codigo, "Equipo d'Ávila")));
        assertEquals(otraCategoria, facade.buscarComputadoraPorId(id).orElseThrow().getIdCategoriaPC());
        assertTrue(facade.desactivarComputadora(id));
        assertFalse(facade.buscarComputadoraPorId(id).orElseThrow().isHabilitada());
        assertTrue(facade.cambiarEstadoComputadora(id, true));
        assertTrue(facade.buscarComputadoraPorId(id).orElseThrow().isHabilitada());
    }

    @Test
    void rechazaCategoriasInactivasEnRegistroActualizacionYHabilitacion() throws SQLException {
        long categoria = facade.registrarCategoriaPC(categoriaDatos());
        String codigo = codigoUnico();
        long id = facade.registrarComputadora(new ComputadoraDatosDTO(categoria, codigo, null));
        assertTrue(facade.desactivarCategoriaPC(categoria));
        assertThrows(ValidacionException.class,
                () -> facade.registrarComputadora(new ComputadoraDatosDTO(categoria, codigoUnico(), null)));
        assertThrows(ValidacionException.class,
                () -> facade.actualizarComputadora(id, new ComputadoraDatosDTO(categoria, codigo, "Cambio")));
        assertTrue(facade.cambiarEstadoComputadora(id, false));
        assertThrows(ValidacionException.class, () -> facade.cambiarEstadoComputadora(id, true));
        assertFalse(facade.buscarComputadoraPorId(id).orElseThrow().isHabilitada());
    }

    @Test
    void rechazaDuplicadosSegunLaIntercalacionDeMySQL() throws SQLException {
        UsuarioDatosDTO usuario = usuarioDatos();
        facade.registrarUsuario(usuario, contrasena());
        assertThrows(ValidacionException.class, () -> facade.registrarUsuario(new UsuarioDatosDTO(
                "Nombre", "Apellido", usuario.username().toUpperCase(Locale.ROOT), "CLIENTE"), contrasena()));
        long otroUsuario = facade.registrarUsuario(usuarioDatos(), contrasena());
        assertThrows(ValidacionException.class, () -> facade.actualizarUsuario(otroUsuario, usuario));

        CategoriaPCDatosDTO categoriaDatos = categoriaDatos();
        long categoria = facade.registrarCategoriaPC(categoriaDatos);
        assertThrows(ValidacionException.class, () -> facade.registrarCategoriaPC(categoriaDatos));
        long otraCategoria = facade.registrarCategoriaPC(categoriaDatos());
        assertThrows(ValidacionException.class, () -> facade.actualizarCategoriaPC(otraCategoria, categoriaDatos));

        ComputadoraDatosDTO computadora = new ComputadoraDatosDTO(categoria, codigoUnico(), null);
        facade.registrarComputadora(computadora);
        assertThrows(ValidacionException.class, () -> facade.registrarComputadora(computadora));
        long otraPC = facade.registrarComputadora(new ComputadoraDatosDTO(categoria, codigoUnico(), null));
        assertThrows(ValidacionException.class, () -> facade.actualizarComputadora(otraPC, computadora));
    }

    @Test
    void permiteRevertirOperacionesDeLosTresServicios() throws SQLException {
        long usuario = facade.registrarUsuario(usuarioDatos(), contrasena());
        long categoria = facade.registrarCategoriaPC(categoriaDatos());
        long computadora = facade.registrarComputadora(new ComputadoraDatosDTO(categoria, codigoUnico(), null));
        assertFalse(connection.isClosed());
        assertFalse(connection.getAutoCommit());
        connection.rollback();
        try (Connection verificacion = DatabaseConnection.getConnection()) {
            assertTrue(new UsuarioJdbcDAO(verificacion).buscarPorId(usuario).isEmpty());
            assertTrue(new CategoriaPCJdbcDAO(verificacion).buscarPorId(categoria).isEmpty());
            assertTrue(new ComputadoraJdbcDAO(verificacion).buscarPorId(computadora).isEmpty());
        }
    }

    private UsuarioDatosDTO usuarioDatos() {
        return new UsuarioDatosDTO("María", "O'Connor", "it." + unico() + "@example.invalid", "CLIENTE");
    }

    private CategoriaPCDatosDTO categoriaDatos() {
        return new CategoriaPCDatosDTO("IT-" + unico(), new BigDecimal("4.50"));
    }

    private String codigoUnico() {
        return "IT-" + unico().substring(0, 17).toUpperCase(Locale.ROOT);
    }

    private String unico() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private char[] contrasena() {
        return "Clave de prueba segura".toCharArray();
    }
}
