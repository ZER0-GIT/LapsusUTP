package pe.edu.utp.lapsusutp.dao;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.utp.lapsusutp.config.DatabaseConnection;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;
import pe.edu.utp.lapsusutp.model.Usuario;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcDaoIT {

    private Connection connection;
    private UsuarioDAO usuarioDAO;
    private CategoriaPCDAO categoriaDAO;
    private ComputadoraDAO computadoraDAO;

    @BeforeEach
    void abrirConexion() throws SQLException {
        connection = DatabaseConnection.getConnection();
        connection.setAutoCommit(false);
        usuarioDAO = new UsuarioJdbcDAO(connection);
        categoriaDAO = new CategoriaPCJdbcDAO(connection);
        computadoraDAO = new ComputadoraJdbcDAO(connection);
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
    void conectaConMySQLLocal() throws SQLException {
        assertTrue(connection.isValid(5));
        assertEquals("MySQL", connection.getMetaData().getDatabaseProductName());
        assertEquals(8, connection.getMetaData().getDatabaseMajorVersion());
        assertEquals(System.getenv("DB_NAME"), connection.getCatalog());
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1");
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }

    @Test
    void registraBuscaListaActualizaYDesactivaUsuario() throws SQLException {
        Usuario nuevo = nuevoUsuario();
        nuevo.setSaldo(new BigDecimal("12.34"));
        long id = usuarioDAO.registrar(nuevo);
        assertTrue(id > 0);

        Usuario usuario = usuarioDAO.buscarPorId(id).orElseThrow();
        assertEquals(Long.valueOf(id), usuario.getIdUsuario());
        assertEquals(nuevo.getNombres(), usuario.getNombres());
        assertEquals(nuevo.getApellidos(), usuario.getApellidos());
        assertEquals(nuevo.getCorreo(), usuario.getCorreo());
        assertEquals(nuevo.getContrasenaHash(), usuario.getContrasenaHash());
        assertEquals("CLIENTE", usuario.getRol());
        assertEquals(new BigDecimal("12.34"), usuario.getSaldo());
        assertTrue(usuario.isActivo());
        assertNotNull(usuario.getCreadoEn());
        assertTrue(usuarioDAO.listar().stream().anyMatch(item -> item.getIdUsuario().equals(id)));

        usuario.setNombres("Lucía");
        usuario.setApellidos("D'Ávila");
        usuario.setCorreo("it." + identificadorUnico() + "@example.invalid");
        usuario.setContrasenaHash("fixture-" + identificadorUnico());
        usuario.setSaldo(new BigDecimal("8.56"));
        assertTrue(usuarioDAO.actualizar(usuario));

        Usuario actualizado = usuarioDAO.buscarPorId(id).orElseThrow();
        assertEquals(usuario.getNombres(), actualizado.getNombres());
        assertEquals(usuario.getApellidos(), actualizado.getApellidos());
        assertEquals(usuario.getCorreo(), actualizado.getCorreo());
        assertEquals(usuario.getContrasenaHash(), actualizado.getContrasenaHash());
        assertEquals(new BigDecimal("8.56"), actualizado.getSaldo());
        assertEquals(usuario.getCreadoEn(), actualizado.getCreadoEn());

        assertTrue(usuarioDAO.desactivar(id));
        assertFalse(usuarioDAO.buscarPorId(id).orElseThrow().isActivo());
        assertTrue(usuarioDAO.listar().stream().anyMatch(item -> item.getIdUsuario().equals(id) && !item.isActivo()));
    }

    @Test
    void conservaLosTresRolesDeUsuario() throws SQLException {
        for (String rol : List.of("ADMIN", "OPERADOR", "CLIENTE")) {
            Usuario usuario = nuevoUsuario();
            usuario.setRol(rol);
            long id = usuarioDAO.registrar(usuario);
            assertEquals(rol, usuarioDAO.buscarPorId(id).orElseThrow().getRol());
        }
    }

    @Test
    void registraBuscaListaActualizaYDesactivaCategoria() throws SQLException {
        CategoriaPC nueva = nuevaCategoria();
        long id = categoriaDAO.registrar(nueva);
        assertTrue(id > 0);

        CategoriaPC categoria = categoriaDAO.buscarPorId(id).orElseThrow();
        assertEquals(Long.valueOf(id), categoria.getIdCategoriaPC());
        assertEquals(nueva.getNombre(), categoria.getNombre());
        assertEquals(new BigDecimal("3.45"), categoria.getTarifaHora());
        assertTrue(categoria.isActiva());
        assertTrue(categoriaDAO.listar().stream().anyMatch(item -> item.getIdCategoriaPC().equals(id)));

        categoria.setNombre("IT-D'Ávila-" + identificadorUnico());
        categoria.setTarifaHora(new BigDecimal("6.78"));
        assertTrue(categoriaDAO.actualizar(categoria));
        CategoriaPC actualizada = categoriaDAO.buscarPorId(id).orElseThrow();
        assertEquals(categoria.getNombre(), actualizada.getNombre());
        assertEquals(new BigDecimal("6.78"), actualizada.getTarifaHora());

        assertTrue(categoriaDAO.desactivar(id));
        assertFalse(categoriaDAO.buscarPorId(id).orElseThrow().isActiva());
        assertTrue(categoriaDAO.listar().stream().anyMatch(item -> item.getIdCategoriaPC().equals(id) && !item.isActiva()));
    }

    @Test
    void registraBuscaListaActualizaYDesactivaComputadora() throws SQLException {
        long idCategoria = categoriaDAO.registrar(nuevaCategoria());
        Computadora nueva = nuevaComputadora(idCategoria);
        long id = computadoraDAO.registrar(nueva);
        assertTrue(id > 0);

        Computadora computadora = computadoraDAO.buscarPorId(id).orElseThrow();
        assertEquals(Long.valueOf(id), computadora.getIdComputadora());
        assertEquals(Long.valueOf(idCategoria), computadora.getIdCategoriaPC());
        assertEquals(nueva.getCodigo(), computadora.getCodigo());
        assertNull(computadora.getDescripcion());
        assertTrue(computadora.isHabilitada());
        assertTrue(computadoraDAO.listar().stream().anyMatch(item -> item.getIdComputadora().equals(id)));

        long idOtraCategoria = categoriaDAO.registrar(nuevaCategoria());
        computadora.setIdCategoriaPC(idOtraCategoria);
        computadora.setCodigo("IT-" + identificadorUnico().substring(0, 17));
        computadora.setDescripcion("Equipo de prueba d'Ávila");
        assertTrue(computadoraDAO.actualizar(computadora));
        Computadora actualizada = computadoraDAO.buscarPorId(id).orElseThrow();
        assertEquals(Long.valueOf(idOtraCategoria), actualizada.getIdCategoriaPC());
        assertEquals(computadora.getCodigo(), actualizada.getCodigo());
        assertEquals(computadora.getDescripcion(), actualizada.getDescripcion());

        assertTrue(computadoraDAO.desactivar(id));
        assertFalse(computadoraDAO.buscarPorId(id).orElseThrow().isHabilitada());
        assertTrue(computadoraDAO.listar().stream().anyMatch(item -> item.getIdComputadora().equals(id) && !item.isHabilitada()));
    }

    @Test
    void informaRegistrosInexistentes() throws SQLException {
        assertTrue(usuarioDAO.buscarPorId(-1).isEmpty());
        assertTrue(categoriaDAO.buscarPorId(-1).isEmpty());
        assertTrue(computadoraDAO.buscarPorId(-1).isEmpty());
        assertFalse(usuarioDAO.desactivar(-1));
        assertFalse(categoriaDAO.desactivar(-1));
        assertFalse(computadoraDAO.desactivar(-1));

        Usuario usuario = nuevoUsuario();
        usuario.setIdUsuario(-1L);
        assertFalse(usuarioDAO.actualizar(usuario));

        CategoriaPC categoria = nuevaCategoria();
        categoria.setIdCategoriaPC(-1L);
        assertFalse(categoriaDAO.actualizar(categoria));

        long idCategoria = categoriaDAO.registrar(nuevaCategoria());
        Computadora computadora = nuevaComputadora(idCategoria);
        computadora.setIdComputadora(-1L);
        assertFalse(computadoraDAO.actualizar(computadora));
    }

    @Test
    void propagaErroresDeClavesUnicas() throws SQLException {
        Usuario usuario = nuevoUsuario();
        usuarioDAO.registrar(usuario);
        assertEquals(1062, assertThrows(SQLException.class, () -> usuarioDAO.registrar(usuario)).getErrorCode());

        CategoriaPC categoria = nuevaCategoria();
        long idCategoria = categoriaDAO.registrar(categoria);
        assertEquals(1062, assertThrows(SQLException.class, () -> categoriaDAO.registrar(categoria)).getErrorCode());

        Computadora computadora = nuevaComputadora(idCategoria);
        computadoraDAO.registrar(computadora);
        assertEquals(1062, assertThrows(SQLException.class, () -> computadoraDAO.registrar(computadora)).getErrorCode());
    }

    @Test
    void rechazaComputadoraConCategoriaInexistente() throws SQLException {
        assertTrue(categoriaDAO.buscarPorId(Long.MAX_VALUE).isEmpty());
        Computadora computadora = nuevaComputadora(Long.MAX_VALUE);
        SQLException exception = assertThrows(SQLException.class, () -> computadoraDAO.registrar(computadora));
        assertEquals(1452, exception.getErrorCode());
    }

    @Test
    void conservaRestriccionesDeSaldoYTarifa() {
        Usuario usuario = nuevoUsuario();
        usuario.setSaldo(new BigDecimal("-0.01"));
        assertEquals(3819, assertThrows(SQLException.class, () -> usuarioDAO.registrar(usuario)).getErrorCode());

        CategoriaPC categoria = nuevaCategoria();
        categoria.setTarifaHora(BigDecimal.ZERO);
        assertEquals(3819, assertThrows(SQLException.class, () -> categoriaDAO.registrar(categoria)).getErrorCode());
    }

    @Test
    void permiteRollbackCompartidoSinCerrarNiConfirmarLaConexion() throws SQLException {
        long idUsuario = usuarioDAO.registrar(nuevoUsuario());
        long idCategoria = categoriaDAO.registrar(nuevaCategoria());
        long idComputadora = computadoraDAO.registrar(nuevaComputadora(idCategoria));
        assertFalse(connection.isClosed());
        assertFalse(connection.getAutoCommit());

        connection.rollback();

        try (Connection verificacion = DatabaseConnection.getConnection()) {
            assertTrue(new UsuarioJdbcDAO(verificacion).buscarPorId(idUsuario).isEmpty());
            assertTrue(new CategoriaPCJdbcDAO(verificacion).buscarPorId(idCategoria).isEmpty());
            assertTrue(new ComputadoraJdbcDAO(verificacion).buscarPorId(idComputadora).isEmpty());
        }
    }

    private Usuario nuevoUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNombres("María");
        usuario.setApellidos("O'Connor");
        usuario.setCorreo("it." + identificadorUnico() + "@example.invalid");
        usuario.setContrasenaHash("fixture-" + identificadorUnico());
        return usuario;
    }

    private CategoriaPC nuevaCategoria() {
        CategoriaPC categoria = new CategoriaPC();
        categoria.setNombre("IT-" + identificadorUnico());
        categoria.setTarifaHora(new BigDecimal("3.45"));
        return categoria;
    }

    private Computadora nuevaComputadora(long idCategoria) {
        Computadora computadora = new Computadora();
        computadora.setIdCategoriaPC(idCategoria);
        computadora.setCodigo("IT-" + identificadorUnico().substring(0, 17));
        return computadora;
    }

    private String identificadorUnico() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
