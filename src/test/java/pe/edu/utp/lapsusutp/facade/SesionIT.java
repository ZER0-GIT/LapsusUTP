package pe.edu.utp.lapsusutp.facade;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.utp.lapsusutp.config.DatabaseConnection;
import pe.edu.utp.lapsusutp.dao.CategoriaPCJdbcDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraJdbcDAO;
import pe.edu.utp.lapsusutp.dao.SesionJdbcDAO;
import pe.edu.utp.lapsusutp.dao.UsuarioJdbcDAO;
import pe.edu.utp.lapsusutp.dto.SesionDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;
import pe.edu.utp.lapsusutp.model.EstadoSesion;
import pe.edu.utp.lapsusutp.model.Sesion;
import pe.edu.utp.lapsusutp.model.TipoSesion;
import pe.edu.utp.lapsusutp.model.Usuario;
import pe.edu.utp.lapsusutp.service.ValidacionException;
import pe.edu.utp.lapsusutp.support.RelojPrueba;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SesionIT {

    private Connection connection;
    private LapsusFacade facade;
    private SesionJdbcDAO sesionDAO;
    private RelojPrueba reloj;
    private long operador;
    private long cliente;
    private long categoria;
    private long pc;
    private long otraPC;

    @BeforeEach
    void prepararDatosPropios() throws SQLException {
        connection = DatabaseConnection.getConnection();
        connection.setAutoCommit(false);
        reloj = new RelojPrueba();
        facade = new LapsusFacade(connection, reloj);
        sesionDAO = new SesionJdbcDAO(connection);
        operador = usuario("OPERADOR", BigDecimal.ZERO, true);
        cliente = usuario("CLIENTE", new BigDecimal("1.00"), true);
        CategoriaPC nueva = new CategoriaPC();
        nueva.setNombre("IT-Sesion-" + unico());
        nueva.setTarifaHora(new BigDecimal("3.00"));
        categoria = new CategoriaPCJdbcDAO(connection).registrar(nueva);
        pc = computadora();
        otraPC = computadora();
    }

    @AfterEach
    void revertirYCerrar() throws SQLException {
        if (connection != null) {
            try (Connection connectionToClose = connection) {
                connectionToClose.rollback();
            }
        }
    }

    @Test
    void iniciaLibreCalculaProporcionalYConsultaPorPC() throws SQLException {
        SesionDTO inicio = facade.iniciarSesionLibre(pc, null, operador);
        assertEquals(TipoSesion.LIBRE, inicio.tipo());
        assertEquals(inicio.idSesion(), facade.consultarSesionActivaPorComputadora(pc).orElseThrow().idSesion());
        assertTrue(facade.consultarSesionActivaPorComputadora(otraPC).isEmpty());
        reloj.avanzar(Duration.ofSeconds(90));
        assertEquals(Duration.ofSeconds(90), facade.consultarTiempoEfectivo(inicio.idSesion()));
        SesionDTO fin = facade.finalizarSesion(inicio.idSesion(), operador);
        assertEquals(new BigDecimal("0.075000"), fin.consumoAcumulado());
        assertEquals(new BigDecimal("0.08"), fin.montoEstimado());
        assertEquals(new BigDecimal("0.00"), fin.montoCobrado());
        assertEquals(EstadoSesion.FINALIZADA, fin.estado());
        assertTrue(facade.consultarSesionActivaPorComputadora(pc).isEmpty());
        assertEquals(inicio.iniciadaEn().plusSeconds(90), fin.finalizadaEn());
    }

    @Test
    void impideDosSesionesVigentesEnLaMismaComputadora() throws SQLException {
        long id = facade.iniciarSesionLibre(pc, null, operador).idSesion();
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionLibre(pc, null, operador));
        Sesion duplicada = sesionDAO.buscarPorId(id).orElseThrow();
        assertEquals(1062, assertThrows(SQLException.class, () -> sesionDAO.registrar(duplicada)).getErrorCode());
        facade.pausarSesion(id, operador);
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionLibre(pc, null, operador));
        facade.finalizarSesion(id, operador);
        assertNotEquals(id, facade.iniciarSesionLibre(pc, null, operador).idSesion());
    }

    @Test
    void impideDosSesionesVigentesDelMismoCliente() throws SQLException {
        long id = facade.iniciarSesionLibre(pc, cliente, operador).idSesion();
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionCuenta(otraPC, cliente, operador));
        Sesion duplicada = sesionDAO.buscarPorId(id).orElseThrow();
        duplicada.setIdComputadora(otraPC);
        assertEquals(1062, assertThrows(SQLException.class, () -> sesionDAO.registrar(duplicada)).getErrorCode());
        facade.pausarSesion(id, operador);
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionLibre(otraPC, cliente, operador));
    }

    @Test
    void excluyePausasYNoAcumulaRedondeosPorTramo() throws SQLException {
        long id = facade.iniciarSesionLibre(pc, null, operador).idSesion();
        for (int tramo = 0; tramo < 10; tramo++) {
            reloj.avanzar(Duration.ofSeconds(1));
            facade.pausarSesion(id, operador);
            reloj.avanzar(Duration.ofHours(1));
            assertEquals(tramo + 1, facade.consultarTiempoEfectivo(id).getSeconds());
            facade.reanudarSesion(id, operador);
        }
        SesionDTO fin = facade.finalizarSesion(id, operador);
        assertEquals(10, fin.segundosEfectivos());
        assertEquals(new BigDecimal("0.008333"), fin.consumoAcumulado());
        Sesion persistida = sesionDAO.buscarPorId(id).orElseThrow();
        assertEquals(Long.valueOf(operador), persistida.getPausadaPor());
        assertEquals("OPERADOR", persistida.getRolPersonalPausa());
        assertThrows(ValidacionException.class, () -> facade.reanudarSesion(id, operador));
    }

    @Test
    void soloPersonalActivoPuedePausarYReanudar() throws SQLException {
        long id = facade.iniciarSesionLibre(pc, null, operador).idSesion();
        long inactivo = usuario("OPERADOR", BigDecimal.ZERO, false);
        assertThrows(ValidacionException.class, () -> facade.pausarSesion(id, cliente));
        assertThrows(ValidacionException.class, () -> facade.pausarSesion(id, inactivo));
        assertEquals(EstadoSesion.ACTIVA, sesionDAO.buscarPorId(id).orElseThrow().getEstado());
        facade.pausarSesion(id, operador);
        assertThrows(ValidacionException.class, () -> facade.reanudarSesion(id, cliente));
        assertEquals(EstadoSesion.PAUSADA, sesionDAO.buscarPorId(id).orElseThrow().getEstado());
        long administrador = usuario("ADMIN", BigDecimal.ZERO, true);
        assertEquals(EstadoSesion.ACTIVA, facade.reanudarSesion(id, administrador).estado());
    }

    @Test
    void cierreProgramadoAnticipadoMantieneMontoContratado() throws SQLException {
        long id = facade.iniciarSesionProgramada(pc, null, operador, Duration.ofHours(1)).idSesion();
        reloj.avanzar(Duration.ofMinutes(10));
        assertEquals(Duration.ofMinutes(50), facade.consultarTiempoRestanteProgramada(id));
        SesionDTO fin = facade.finalizarSesion(id, operador);
        assertEquals(600, fin.segundosEfectivos());
        assertEquals(0L, fin.segundosRestantes());
        assertEquals(new BigDecimal("0.500000"), fin.consumoAcumulado());
        assertEquals(new BigDecimal("3.00"), fin.montoEstimado());
        assertEquals(new BigDecimal("0.00"), fin.montoCobrado());
        assertFalse(facade.debeFinalizarSesionAutomaticamente(id));
        assertEquals(new BigDecimal("3.00"), sesionDAO.buscarPorId(id).orElseThrow().getMontoProgramado());
    }

    @Test
    void detectaLimiteProgramadoSinEscribirYRespetaLasPausas() throws SQLException {
        SesionDTO inicio = facade.iniciarSesionProgramada(pc, null, operador, Duration.ofMinutes(10));
        long id = inicio.idSesion();
        reloj.avanzar(Duration.ofMinutes(2));
        facade.pausarSesion(id, operador);
        reloj.avanzar(Duration.ofHours(1));
        assertFalse(facade.debeFinalizarSesionAutomaticamente(id));
        facade.reanudarSesion(id, operador);
        reloj.avanzar(Duration.ofMinutes(20));
        assertTrue(facade.debeFinalizarSesionAutomaticamente(id));
        assertEquals(600, facade.consultarSesion(id).segundosEfectivos());
        Sesion persistida = sesionDAO.buscarPorId(id).orElseThrow();
        assertEquals(120, persistida.getSegundosEfectivos());
        assertEquals(EstadoSesion.ACTIVA, persistida.getEstado());
        SesionDTO fin = facade.finalizarSesion(id, operador);
        assertEquals(inicio.iniciadaEn().plusHours(1).plusMinutes(10), fin.finalizadaEn());
        assertEquals(600, fin.segundosEfectivos());
    }

    @Test
    void limitaCuentaSinDescontarSaldoNiCrearPagos() throws SQLException {
        SesionDTO inicio = facade.iniciarSesionCuenta(pc, cliente, operador);
        assertEquals(Duration.ofMinutes(20), facade.consultarTiempoEquivalenteSaldo(inicio.idSesion()));
        reloj.avanzar(Duration.ofDays(1));
        SesionDTO consulta = facade.consultarSesion(inicio.idSesion());
        assertEquals(1200, consulta.segundosEfectivos());
        assertTrue(consulta.debeFinalizarAutomaticamente());
        assertEquals(new BigDecimal("1.000000"), consulta.consumoAcumulado());
        SesionDTO fin = facade.finalizarSesion(inicio.idSesion(), operador);
        assertEquals(inicio.iniciadaEn().plusMinutes(20), fin.finalizadaEn());
        assertEquals(new BigDecimal("0.00"), fin.montoCobrado());
        assertEquals(new BigDecimal("1.00"), new UsuarioJdbcDAO(connection).buscarPorId(cliente).orElseThrow().getSaldo());
        assertEquals(0, contar("SELECT COUNT(*) FROM pago WHERE id_usuario = ?", cliente));
        assertEquals(0, contar("SELECT COUNT(*) FROM movimiento_saldo WHERE id_usuario = ?", cliente));
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionCuenta(pc, cliente, operador));
    }

    @Test
    void restaConsumoPendienteDeSesionesAnteriores() throws SQLException {
        long primera = facade.iniciarSesionCuenta(pc, cliente, operador).idSesion();
        reloj.avanzar(Duration.ofMinutes(10));
        facade.finalizarSesion(primera, operador);
        long segunda = facade.iniciarSesionCuenta(otraPC, cliente, operador).idSesion();
        assertEquals(Duration.ofMinutes(10), facade.consultarTiempoEquivalenteSaldo(segunda));
        reloj.avanzar(Duration.ofHours(1));
        assertEquals(new BigDecimal("0.500000"), facade.finalizarSesion(segunda, operador).consumoAcumulado());
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionCuenta(pc, cliente, operador));
    }

    @Test
    void validaSaldoDisponibleYTarifaGuardadaAlIniciar() throws SQLException {
        long sinSaldo = usuario("CLIENTE", BigDecimal.ZERO, true);
        assertThrows(ValidacionException.class, () -> facade.iniciarSesionCuenta(pc, sinSaldo, operador));
        long id = facade.iniciarSesionLibre(pc, null, operador).idSesion();
        CategoriaPC modificada = new CategoriaPCJdbcDAO(connection).buscarPorId(categoria).orElseThrow();
        modificada.setTarifaHora(new BigDecimal("8.00"));
        new CategoriaPCJdbcDAO(connection).actualizar(modificada);
        reloj.avanzar(Duration.ofHours(1));
        assertEquals(new BigDecimal("3.000000"), facade.finalizarSesion(id, operador).consumoAcumulado());
    }

    @Test
    void bloqueosRequierenTransaccionExplicita() throws SQLException {
        try (Connection sinTransaccion = DatabaseConnection.getConnection()) {
            SesionJdbcDAO dao = new SesionJdbcDAO(sinTransaccion);
            assertThrows(SQLException.class, () -> dao.buscarPorIdParaActualizar(1));
            assertThrows(SQLException.class, () -> dao.registrar(new Sesion()));
            assertThrows(SQLException.class, () -> new UsuarioJdbcDAO(sinTransaccion).buscarPorIdParaActualizar(1));
            assertThrows(SQLException.class, () -> new ComputadoraJdbcDAO(sinTransaccion).buscarPorIdParaActualizar(1));
        }
    }

    @Test
    void revierteSesionCompletaSinAfectarDatosExistentes() throws SQLException {
        long id = facade.iniciarSesionLibre(pc, null, operador).idSesion();
        reloj.avanzar(Duration.ofMinutes(10));
        facade.finalizarSesion(id, operador);
        connection.rollback();
        try (Connection verificacion = DatabaseConnection.getConnection()) {
            assertTrue(new SesionJdbcDAO(verificacion).buscarPorId(id).isEmpty());
        }
    }

    private long usuario(String rol, BigDecimal saldo, boolean activo) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setNombres("Prueba");
        usuario.setApellidos("Sesión");
        usuario.setCorreo("it." + unico() + "@example.invalid");
        usuario.setContrasenaHash("fixture-no-autenticable");
        usuario.setRol(rol);
        usuario.setSaldo(saldo);
        usuario.setActivo(activo);
        return new UsuarioJdbcDAO(connection).registrar(usuario);
    }

    private long computadora() throws SQLException {
        Computadora computadora = new Computadora();
        computadora.setIdCategoriaPC(categoria);
        computadora.setCodigo("IT-" + unico().substring(0, 17));
        return new ComputadoraJdbcDAO(connection).registrar(computadora);
    }

    private long contar(String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getLong(1);
            }
        }
    }

    private String unico() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
