package pe.edu.utp.lapsusutp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import pe.edu.utp.lapsusutp.dao.UsuarioDAO;
import pe.edu.utp.lapsusutp.dto.UsuarioDatosDTO;
import pe.edu.utp.lapsusutp.model.Usuario;
import pe.edu.utp.lapsusutp.util.PasswordHasher;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioServiceTest {

    private static final UsuarioDatosDTO DATOS = new UsuarioDatosDTO(" María ", " O'Connor ",
            " CLIENTE@EXAMPLE.INVALID ", "cliente");

    @ParameterizedTest
    @MethodSource("datosInvalidos")
    void validaDatosAntesDelDAO(UsuarioDatosDTO datos) {
        UsuarioService service = new UsuarioService(DAOSimulados.prohibido(UsuarioDAO.class));
        assertThrows(ValidacionException.class, () -> service.registrar(datos, contrasena()));
    }

    static Stream<UsuarioDatosDTO> datosInvalidos() {
        return Stream.of(null,
                new UsuarioDatosDTO(" ", "Apellido", "a@example.invalid", "CLIENTE"),
                new UsuarioDatosDTO("a".repeat(101), "Apellido", "a@example.invalid", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", null, "a@example.invalid", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", "a".repeat(101), "a@example.invalid", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", "Apellido", " ", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", "Apellido", "sin-arroba", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", "Apellido", "a b@example.invalid", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", "Apellido", "a".repeat(250) + "@example.invalid", "CLIENTE"),
                new UsuarioDatosDTO("Nombre", "Apellido", "a@example.invalid", "OTRO"));
    }

    @ParameterizedTest
    @MethodSource("contrasenasInvalidas")
    void rechazaContrasenaInvalida(char[] contrasena) {
        UsuarioService service = new UsuarioService(DAOSimulados.prohibido(UsuarioDAO.class));
        assertThrows(ValidacionException.class, () -> service.registrar(DATOS, contrasena));
    }

    static Stream<char[]> contrasenasInvalidas() {
        return Stream.of(null, new char[0], new char[11], new char[129]);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void rechazaIdentificadorInvalido(long id) {
        UsuarioService service = new UsuarioService(DAOSimulados.prohibido(UsuarioDAO.class));
        assertThrows(ValidacionException.class, () -> service.buscarPorId(id));
        assertThrows(ValidacionException.class, () -> service.actualizar(id, DATOS));
        assertThrows(ValidacionException.class, () -> service.cambiarContrasena(id, contrasena()));
        assertThrows(ValidacionException.class, () -> service.desactivar(id));
    }

    @Test
    void evitaUsernameDuplicadoAntesDeRegistrar() {
        Usuario existente = new Usuario();
        existente.setIdUsuario(8L);
        UsuarioDAO dao = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) -> {
            assertEquals("buscarPorCorreo", method.getName());
            assertEquals("cliente@example.invalid", args[0]);
            return Optional.of(existente);
        });
        assertThrows(ValidacionException.class, () -> new UsuarioService(dao).registrar(DATOS, contrasena()));
    }

    @Test
    void registraConHashYSaldoInicialCero() throws SQLException {
        AtomicReference<Usuario> persistido = new AtomicReference<>();
        UsuarioDAO dao = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) -> switch (method.getName()) {
            case "buscarPorCorreo" -> Optional.empty();
            case "registrar" -> {
                persistido.set((Usuario) args[0]);
                yield 7L;
            }
            default -> throw new AssertionError(method.getName());
        });
        assertEquals(7L, new UsuarioService(dao).registrar(DATOS, contrasena()));
        Usuario usuario = persistido.get();
        assertEquals("María", usuario.getNombres());
        assertEquals("O'Connor", usuario.getApellidos());
        assertEquals("cliente@example.invalid", usuario.getCorreo());
        assertEquals("CLIENTE", usuario.getRol());
        assertEquals(BigDecimal.ZERO, usuario.getSaldo());
        assertTrue(usuario.isActivo());
        assertTrue(PasswordHasher.verificar(contrasena(), usuario.getContrasenaHash()));
    }

    @Test
    void traduceColisionDeUsernameEnRegistroConcurrente() {
        UsuarioDAO dao = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) -> {
            if (method.getName().equals("buscarPorCorreo")) {
                return Optional.empty();
            }
            throw new SQLException("Duplicado", "23000", 1062);
        });
        ValidacionException exception = assertThrows(ValidacionException.class,
                () -> new UsuarioService(dao).registrar(DATOS, contrasena()));
        assertInstanceOf(SQLException.class, exception.getCause());
    }

    @Test
    void propagaFallosDePersistenciaSinConfundirlosConDuplicados() {
        SQLException fallo = new SQLException("Conexión interrumpida", "08006");
        UsuarioDAO dao = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) -> {
            throw fallo;
        });
        assertSame(fallo, assertThrows(SQLException.class,
                () -> new UsuarioService(dao).registrar(DATOS, contrasena())));
    }

    @Test
    void permiteActualizarElMismoUsername() throws SQLException {
        Usuario existente = new Usuario();
        existente.setIdUsuario(7L);
        UsuarioDAO dao = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) -> switch (method.getName()) {
            case "buscarPorId", "buscarPorCorreo" -> Optional.of(existente);
            case "actualizar" -> {
                Usuario datos = (Usuario) args[0];
                assertEquals(7L, datos.getIdUsuario());
                assertEquals("cliente@example.invalid", datos.getCorreo());
                yield true;
            }
            default -> throw new AssertionError(method.getName());
        });
        assertTrue(new UsuarioService(dao).actualizar(7, DATOS));
    }

    @Test
    void devuelveDTOAlConsultarYListar() throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(7L);
        usuario.setCorreo("cliente@example.invalid");
        usuario.setContrasenaHash("dato-interno");
        UsuarioDAO dao = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) -> switch (method.getName()) {
            case "buscarPorId" -> Optional.of(usuario);
            case "listar" -> List.of(usuario);
            default -> throw new AssertionError(method.getName());
        });
        UsuarioService service = new UsuarioService(dao);
        assertEquals("cliente@example.invalid", service.buscarPorId(7).orElseThrow().username());
        assertEquals(1, service.listar().size());
        assertFalse(service.listar().toString().contains("dato-interno"));
    }

    private static char[] contrasena() {
        return "Clave de prueba 2026".toCharArray();
    }
}
