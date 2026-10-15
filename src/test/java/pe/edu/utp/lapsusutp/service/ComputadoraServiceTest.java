package pe.edu.utp.lapsusutp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import pe.edu.utp.lapsusutp.dao.CategoriaPCDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraDAO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;

import java.sql.SQLException;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ComputadoraServiceTest {

    @ParameterizedTest
    @MethodSource("datosInvalidos")
    void validaDatosAntesDeConsultarDAO(ComputadoraDatosDTO datos) {
        ComputadoraService service = new ComputadoraService(DAOSimulados.prohibido(ComputadoraDAO.class),
                DAOSimulados.prohibido(CategoriaPCDAO.class));
        assertThrows(ValidacionException.class, () -> service.registrar(datos));
        assertThrows(ValidacionException.class, () -> service.actualizar(1, datos));
    }

    static Stream<ComputadoraDatosDTO> datosInvalidos() {
        return Stream.of(null,
                new ComputadoraDatosDTO(null, "PC-01", null),
                new ComputadoraDatosDTO(0L, "PC-01", null),
                new ComputadoraDatosDTO(1L, " ", null),
                new ComputadoraDatosDTO(1L, "a".repeat(21), null),
                new ComputadoraDatosDTO(1L, "ß".repeat(11), null),
                new ComputadoraDatosDTO(1L, "PC-01", "a".repeat(256)));
    }

    @Test
    void rechazaCategoriaInexistente() {
        CategoriaPCDAO categorias = DAOSimulados.crear(CategoriaPCDAO.class,
                (proxy, method, args) -> Optional.empty());
        ComputadoraService service = new ComputadoraService(DAOSimulados.prohibido(ComputadoraDAO.class), categorias);
        assertThrows(ValidacionException.class, () -> service.registrar(new ComputadoraDatosDTO(1L, "PC-01", null)));
    }

    @Test
    void rechazaCategoriaInactiva() {
        CategoriaPC categoria = new CategoriaPC();
        categoria.setActiva(false);
        CategoriaPCDAO categorias = DAOSimulados.crear(CategoriaPCDAO.class,
                (proxy, method, args) -> Optional.of(categoria));
        ComputadoraService service = new ComputadoraService(DAOSimulados.prohibido(ComputadoraDAO.class), categorias);
        assertThrows(ValidacionException.class, () -> service.registrar(new ComputadoraDatosDTO(1L, "PC-01", null)));
    }

    @Test
    void rechazaCodigoDuplicado() {
        Computadora existente = new Computadora();
        existente.setIdComputadora(9L);
        CategoriaPCDAO categorias = DAOSimulados.crear(CategoriaPCDAO.class,
                (proxy, method, args) -> Optional.of(new CategoriaPC()));
        ComputadoraDAO computadoras = DAOSimulados.crear(ComputadoraDAO.class, (proxy, method, args) -> {
            assertEquals("buscarPorCodigo", method.getName());
            assertEquals("PC-01", args[0]);
            return Optional.of(existente);
        });
        assertThrows(ValidacionException.class, () -> new ComputadoraService(computadoras, categorias)
                .registrar(new ComputadoraDatosDTO(1L, " pc-01 ", null)));
    }

    @Test
    void permiteDeshabilitarAunqueLaCategoriaEsteInactiva() throws SQLException {
        ComputadoraDAO computadoras = DAOSimulados.crear(ComputadoraDAO.class, (proxy, method, args) -> {
            assertEquals("cambiarEstadoAdministrativo", method.getName());
            assertEquals(1L, args[0]);
            assertEquals(false, args[1]);
            return true;
        });
        ComputadoraService service = new ComputadoraService(computadoras, DAOSimulados.prohibido(CategoriaPCDAO.class));
        assertTrue(service.desactivar(1));
    }

    @Test
    void impideHabilitarComputadoraConCategoriaInactiva() {
        Computadora computadora = new Computadora();
        computadora.setIdCategoriaPC(1L);
        CategoriaPC categoria = new CategoriaPC();
        categoria.setActiva(false);
        ComputadoraDAO computadoras = DAOSimulados.crear(ComputadoraDAO.class, (proxy, method, args) -> {
            assertEquals("buscarPorId", method.getName());
            return Optional.of(computadora);
        });
        CategoriaPCDAO categorias = DAOSimulados.crear(CategoriaPCDAO.class,
                (proxy, method, args) -> Optional.of(categoria));
        assertThrows(ValidacionException.class,
                () -> new ComputadoraService(computadoras, categorias).cambiarEstadoAdministrativo(1, true));
    }

    @Test
    void validaIdentificadorAntesDelDAO() {
        ComputadoraService service = new ComputadoraService(DAOSimulados.prohibido(ComputadoraDAO.class),
                DAOSimulados.prohibido(CategoriaPCDAO.class));
        assertThrows(ValidacionException.class, () -> service.buscarPorId(0));
        assertThrows(ValidacionException.class, () -> service.cambiarEstadoAdministrativo(-1, true));
        assertThrows(ValidacionException.class, () -> service.desactivar(0));
    }
}
