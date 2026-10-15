package pe.edu.utp.lapsusutp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import pe.edu.utp.lapsusutp.dao.CategoriaPCDAO;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CategoriaPCServiceTest {

    @ParameterizedTest
    @MethodSource("datosInvalidos")
    void validaDatosSinConsultarDAO(CategoriaPCDatosDTO datos) {
        CategoriaPCService service = new CategoriaPCService(DAOSimulados.prohibido(CategoriaPCDAO.class));
        assertThrows(ValidacionException.class, () -> service.registrar(datos));
        assertThrows(ValidacionException.class, () -> service.actualizar(1, datos));
    }

    static Stream<CategoriaPCDatosDTO> datosInvalidos() {
        return Stream.of(null,
                new CategoriaPCDatosDTO(" ", BigDecimal.ONE),
                new CategoriaPCDatosDTO("a".repeat(51), BigDecimal.ONE),
                new CategoriaPCDatosDTO("Normal", null),
                new CategoriaPCDatosDTO("Normal", BigDecimal.ZERO),
                new CategoriaPCDatosDTO("Normal", new BigDecimal("-1")),
                new CategoriaPCDatosDTO("Normal", new BigDecimal("0.001")),
                new CategoriaPCDatosDTO("Normal", new BigDecimal("100000000")));
    }

    @Test
    void normalizaTarifaSinRedondearImportes() throws SQLException {
        CategoriaPCDAO dao = DAOSimulados.crear(CategoriaPCDAO.class, (proxy, method, args) -> switch (method.getName()) {
            case "buscarPorNombre" -> Optional.empty();
            case "registrar" -> {
                CategoriaPC categoria = (CategoriaPC) args[0];
                assertEquals("Normal", categoria.getNombre());
                assertEquals(new BigDecimal("3.45"), categoria.getTarifaHora());
                assertTrue(categoria.isActiva());
                yield 1L;
            }
            default -> throw new AssertionError(method.getName());
        });
        assertEquals(1, new CategoriaPCService(dao).registrar(
                new CategoriaPCDatosDTO(" Normal ", new BigDecimal("3.4500"))));
    }

    @Test
    void noReactivaCategoriaAlActualizarSusDatos() throws SQLException {
        CategoriaPC existente = new CategoriaPC();
        existente.setIdCategoriaPC(1L);
        existente.setActiva(false);
        CategoriaPCDAO dao = DAOSimulados.crear(CategoriaPCDAO.class, (proxy, method, args) -> switch (method.getName()) {
            case "buscarPorId", "buscarPorNombre" -> Optional.of(existente);
            case "actualizar" -> {
                assertFalse(((CategoriaPC) args[0]).isActiva());
                yield true;
            }
            default -> throw new AssertionError(method.getName());
        });
        assertTrue(new CategoriaPCService(dao).actualizar(1, new CategoriaPCDatosDTO("Normal", BigDecimal.ONE)));
    }

    @Test
    void rechazaCategoriaDuplicada() {
        CategoriaPC existente = new CategoriaPC();
        existente.setIdCategoriaPC(1L);
        CategoriaPCDAO dao = DAOSimulados.crear(CategoriaPCDAO.class, (proxy, method, args) -> {
            assertEquals("buscarPorNombre", method.getName());
            return Optional.of(existente);
        });
        assertThrows(ValidacionException.class,
                () -> new CategoriaPCService(dao).registrar(new CategoriaPCDatosDTO("Normal", BigDecimal.ONE)));
    }

    @Test
    void validaIdentificadorAntesDelDAO() {
        CategoriaPCService service = new CategoriaPCService(DAOSimulados.prohibido(CategoriaPCDAO.class));
        assertThrows(ValidacionException.class, () -> service.buscarPorId(0));
        assertThrows(ValidacionException.class, () -> service.actualizar(-1, null));
        assertThrows(ValidacionException.class, () -> service.desactivar(0));
    }
}
