package pe.edu.utp.lapsusutp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import pe.edu.utp.lapsusutp.dao.*;
import pe.edu.utp.lapsusutp.model.*;
import pe.edu.utp.lapsusutp.support.RelojPrueba;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SesionServiceTest {

    @ParameterizedTest
    @MethodSource("duracionesInvalidas")
    void validaDuracionAntesDelDAO(Duration duracion) {
        SesionService service = sinAccesoDAO();
        assertThrows(ValidacionException.class, () -> service.iniciarProgramada(10, null, 1, duracion));
    }

    static Stream<Duration> duracionesInvalidas() {
        return Stream.of(null, Duration.ZERO, Duration.ofSeconds(-1), Duration.ofNanos(1), Duration.ofSeconds(4_294_967_296L));
    }

    @Test
    void validaIdentificadoresAntesDelDAO() {
        SesionService service = sinAccesoDAO();
        assertThrows(ValidacionException.class, () -> service.iniciarLibre(0, null, 1));
        assertThrows(ValidacionException.class, () -> service.iniciarCuenta(10, 0, 1));
        assertThrows(ValidacionException.class, () -> service.consultarPorId(0));
        assertThrows(ValidacionException.class, () -> service.pausar(0, 1));
        assertThrows(ValidacionException.class, () -> service.reanudar(0, 1));
        assertThrows(ValidacionException.class, () -> service.finalizar(0, 1));
    }

    @Test
    void excluyePausasYRechazaReanudarSesionFinalizada() throws SQLException {
        Escenario e = new Escenario();
        long id = e.service.iniciarLibre(10, null, 1).idSesion();
        e.reloj.avanzar(Duration.ofSeconds(90));
        assertEquals(90, e.service.pausar(id, 1).segundosEfectivos());
        e.reloj.avanzar(Duration.ofHours(2));
        assertEquals(Duration.ofSeconds(90), e.service.consultarTiempoEfectivo(id));
        assertEquals(EstadoSesion.ACTIVA, e.service.reanudar(id, 1).estado());
        e.reloj.avanzar(Duration.ofSeconds(30));
        var fin = e.service.finalizar(id, 1);
        assertEquals(120, fin.segundosEfectivos());
        assertEquals(new BigDecimal("0.100000"), fin.consumoAcumulado());
        assertThrows(ValidacionException.class, () -> e.service.reanudar(id, 1));
        assertThrows(ValidacionException.class, () -> e.service.pausar(id, 1));
    }

    @Test
    void detectaProgramadaVencidaYNoEscribeDuranteConsultas() throws SQLException {
        Escenario e = new Escenario();
        long id = e.service.iniciarProgramada(10, null, 1, Duration.ofMinutes(10)).idSesion();
        e.reloj.avanzar(Duration.ofMinutes(20));
        int escrituras = e.escrituras;
        for (int consulta = 0; consulta < 5; consulta++) {
            assertTrue(e.service.debeFinalizarAutomaticamente(id));
            assertEquals(Duration.ZERO, e.service.consultarTiempoRestanteProgramada(id));
        }
        assertEquals(escrituras, e.escrituras);
        var fin = e.service.pausar(id, 1);
        assertEquals(EstadoSesion.FINALIZADA, fin.estado());
        assertEquals(600, fin.segundosEfectivos());
        assertEquals(new BigDecimal("0.00"), fin.montoCobrado());
    }

    @Test
    void conservaContratoProgramadoEnCierreAnticipado() throws SQLException {
        Escenario e = new Escenario();
        long id = e.service.iniciarProgramada(10, null, 1, Duration.ofMinutes(10)).idSesion();
        e.reloj.avanzar(Duration.ofMinutes(1));
        var fin = e.service.finalizar(id, 1);
        assertEquals(new BigDecimal("0.50"), fin.montoEstimado());
        assertEquals(new BigDecimal("0.050000"), fin.consumoAcumulado());
        assertEquals(0L, fin.segundosRestantes());
    }

    @Test
    void noReutilizaSaldoDeSesionesAnterioresSinLiquidar() throws SQLException {
        Escenario e = new Escenario();
        e.cliente.setSaldo(new BigDecimal("1.00"));
        long primera = e.service.iniciarCuenta(10, 2, 1).idSesion();
        e.reloj.avanzar(Duration.ofMinutes(10));
        e.service.finalizar(primera, 1);
        long segunda = e.service.iniciarCuenta(10, 2, 1).idSesion();
        assertEquals(Duration.ofMinutes(10), e.service.consultarTiempoEquivalenteSaldo(segunda));
        e.reloj.avanzar(Duration.ofDays(1));
        var fin = e.service.finalizar(segunda, 1);
        assertEquals(600, fin.segundosEfectivos());
        assertEquals(new BigDecimal("0.500000"), fin.consumoAcumulado());
        assertEquals(new BigDecimal("1.00"), e.cliente.getSaldo());
        assertThrows(ValidacionException.class, () -> e.service.iniciarCuenta(10, 2, 1));
    }

    @Test
    void impideDuplicadosDePcYCliente() throws SQLException {
        Escenario e = new Escenario();
        e.service.iniciarLibre(10, 2L, 1);
        assertThrows(ValidacionException.class, () -> e.service.iniciarLibre(10, null, 1));
        assertThrows(ValidacionException.class, () -> e.service.iniciarLibre(11, 2L, 1));
    }

    @Test
    void exigePersonalActivoParaControlar() throws SQLException {
        Escenario e = new Escenario();
        long id = e.service.iniciarLibre(10, null, 1).idSesion();
        assertThrows(ValidacionException.class, () -> e.service.pausar(id, 2));
        e.operador.setActivo(false);
        assertThrows(ValidacionException.class, () -> e.service.pausar(id, 1));
        assertThrows(ValidacionException.class, () -> e.service.iniciarLibre(11, null, 1));
    }

    @Test
    void consultaPorPcDescartaUnaSesionFinalizadaEntreLecturas() throws SQLException {
        RelojPrueba reloj = new RelojPrueba();
        Sesion finalizada = new Sesion();
        finalizada.setIdSesion(1L);
        finalizada.setTipo(TipoSesion.LIBRE);
        finalizada.setEstado(EstadoSesion.FINALIZADA);
        finalizada.setTarifaHoraAplicada(BigDecimal.ONE);
        finalizada.setIniciadaEn(java.time.LocalDateTime.ofInstant(reloj.instant(), java.time.ZoneOffset.UTC));
        SesionDAO dao = DAOSimulados.crear(SesionDAO.class, (proxy, method, args) -> Optional.of(finalizada));
        SesionService service = new SesionService(dao, DAOSimulados.prohibido(UsuarioDAO.class),
                DAOSimulados.prohibido(ComputadoraDAO.class), DAOSimulados.prohibido(CategoriaPCDAO.class), reloj);
        assertTrue(service.consultarActivaPorComputadora(10).isEmpty());
    }

    @Test
    void validaDisponibilidadCategoriaYSaldo() {
        Escenario e = new Escenario();
        e.pc.setHabilitada(false);
        assertThrows(ValidacionException.class, () -> e.service.iniciarLibre(10, null, 1));
        e.pc.setHabilitada(true);
        e.categoria.setActiva(false);
        assertThrows(ValidacionException.class, () -> e.service.iniciarLibre(10, null, 1));
        e.categoria.setActiva(true);
        e.cliente.setSaldo(BigDecimal.ZERO);
        assertThrows(ValidacionException.class, () -> e.service.iniciarCuenta(10, 2, 1));
        e.cliente.setSaldo(BigDecimal.ONE);
        e.cliente.setActivo(false);
        assertThrows(ValidacionException.class, () -> e.service.iniciarCuenta(10, 2, 1));
    }

    private SesionService sinAccesoDAO() {
        return new SesionService(DAOSimulados.prohibido(SesionDAO.class), DAOSimulados.prohibido(UsuarioDAO.class),
                DAOSimulados.prohibido(ComputadoraDAO.class), DAOSimulados.prohibido(CategoriaPCDAO.class));
    }

    private static final class Escenario {
        private final RelojPrueba reloj = new RelojPrueba();
        private final Usuario operador = new Usuario();
        private final Usuario cliente = new Usuario();
        private final Computadora pc = new Computadora();
        private final CategoriaPC categoria = new CategoriaPC();
        private final List<Sesion> sesiones = new ArrayList<>();
        private final SesionService service;
        private int escrituras;

        private Escenario() {
            operador.setIdUsuario(1L);
            operador.setRol("OPERADOR");
            cliente.setIdUsuario(2L);
            cliente.setSaldo(new BigDecimal("5.00"));
            pc.setIdComputadora(10L);
            pc.setIdCategoriaPC(20L);
            categoria.setIdCategoriaPC(20L);
            categoria.setTarifaHora(new BigDecimal("3.00"));
            UsuarioDAO usuarios = DAOSimulados.crear(UsuarioDAO.class, (proxy, method, args) ->
                    Optional.of((Long) args[0] == 1 ? operador : cliente));
            ComputadoraDAO computadoras = DAOSimulados.crear(ComputadoraDAO.class,
                    (proxy, method, args) -> Optional.of(pc));
            CategoriaPCDAO categorias = DAOSimulados.crear(CategoriaPCDAO.class,
                    (proxy, method, args) -> Optional.of(categoria));
            SesionDAO dao = DAOSimulados.crear(SesionDAO.class, (proxy, method, args) -> switch (method.getName()) {
                case "registrar" -> {
                    Sesion sesion = (Sesion) args[0];
                    long id = sesiones.size() + 1L;
                    sesion.setIdSesion(id);
                    sesiones.add(sesion);
                    escrituras++;
                    yield id;
                }
                case "actualizarControl" -> {
                    escrituras++;
                    yield true;
                }
                case "buscarPorId", "buscarPorIdParaActualizar" -> sesiones.stream()
                        .filter(s -> s.getIdSesion().equals(args[0])).findFirst();
                case "buscarVigentePorComputadora" -> sesiones.stream()
                        .filter(s -> s.getIdComputadora().equals(args[0]) && s.getEstado() != EstadoSesion.FINALIZADA).findFirst();
                case "buscarVigentePorCliente" -> sesiones.stream()
                        .filter(s -> args[0].equals(s.getIdCliente()) && s.getEstado() != EstadoSesion.FINALIZADA).findFirst();
                case "listarCuentaPendientePorClienteParaActualizar" -> sesiones.stream()
                        .filter(s -> s.getTipo() == TipoSesion.CUENTA && s.getConsumoAcumulado().compareTo(s.getMontoCobrado()) > 0).toList();
                default -> throw new AssertionError(method.getName());
            });
            service = new SesionService(dao, usuarios, computadoras, categorias, reloj);
        }
    }
}
