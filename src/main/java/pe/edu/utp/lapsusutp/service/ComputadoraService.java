package pe.edu.utp.lapsusutp.service;

import pe.edu.utp.lapsusutp.dao.CategoriaPCDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraDAO;
import pe.edu.utp.lapsusutp.dto.ComputadoraDatosDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class ComputadoraService {

    private final ComputadoraDAO computadoraDAO;
    private final CategoriaPCDAO categoriaDAO;

    public ComputadoraService(ComputadoraDAO computadoraDAO, CategoriaPCDAO categoriaDAO) {
        this.computadoraDAO = Objects.requireNonNull(computadoraDAO);
        this.categoriaDAO = Objects.requireNonNull(categoriaDAO);
    }

    public long registrar(ComputadoraDatosDTO datos) throws SQLException {
        Computadora computadora = validarDatos(datos);
        comprobarCategoriaActiva(computadora.getIdCategoriaPC());
        comprobarCodigoDisponible(computadora.getCodigo(), null);
        try {
            return computadoraDAO.registrar(computadora);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("El código de computadora ya está registrado.", exception);
            }
            throw exception;
        }
    }

    public Optional<Computadora> buscarPorId(long idComputadora) throws SQLException {
        Validaciones.id(idComputadora);
        return computadoraDAO.buscarPorId(idComputadora);
    }

    public List<Computadora> listar() throws SQLException {
        return computadoraDAO.listar();
    }

    public boolean actualizar(long idComputadora, ComputadoraDatosDTO datos) throws SQLException {
        Validaciones.id(idComputadora);
        Computadora computadora = validarDatos(datos);
        Optional<Computadora> existente = computadoraDAO.buscarPorId(idComputadora);
        if (existente.isEmpty()) {
            return false;
        }
        comprobarCategoriaActiva(computadora.getIdCategoriaPC());
        comprobarCodigoDisponible(computadora.getCodigo(), idComputadora);
        computadora.setIdComputadora(idComputadora);
        computadora.setHabilitada(existente.get().isHabilitada());
        try {
            return computadoraDAO.actualizar(computadora);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("El código de computadora ya está registrado.", exception);
            }
            throw exception;
        }
    }

    public boolean cambiarEstadoAdministrativo(long idComputadora, boolean habilitada) throws SQLException {
        Validaciones.id(idComputadora);
        if (habilitada) {
            Optional<Computadora> computadora = computadoraDAO.buscarPorId(idComputadora);
            if (computadora.isEmpty()) {
                return false;
            }
            comprobarCategoriaActiva(computadora.get().getIdCategoriaPC());
        }
        return computadoraDAO.cambiarEstadoAdministrativo(idComputadora, habilitada);
    }

    public boolean desactivar(long idComputadora) throws SQLException {
        return cambiarEstadoAdministrativo(idComputadora, false);
    }

    private Computadora validarDatos(ComputadoraDatosDTO datos) {
        if (datos == null) {
            throw new ValidacionException("Los datos de la computadora son obligatorios.");
        }
        Validaciones.id(datos.idCategoriaPC());
        Computadora computadora = new Computadora();
        computadora.setIdCategoriaPC(datos.idCategoriaPC());
        String codigo = datos.codigo() == null ? null : datos.codigo().toUpperCase(Locale.ROOT);
        computadora.setCodigo(Validaciones.texto(codigo, 20, "Código"));
        if (datos.descripcion() != null && !datos.descripcion().isBlank()) {
            computadora.setDescripcion(Validaciones.texto(datos.descripcion(), 255, "Descripción"));
        }
        return computadora;
    }

    private void comprobarCategoriaActiva(long idCategoriaPC) throws SQLException {
        CategoriaPC categoria = categoriaDAO.buscarPorId(idCategoriaPC)
                .orElseThrow(() -> new ValidacionException("La categoría asignada no existe."));
        if (!categoria.isActiva()) {
            throw new ValidacionException("La categoría asignada está inactiva.");
        }
    }

    private void comprobarCodigoDisponible(String codigo, Long idActual) throws SQLException {
        Optional<Computadora> encontrado = computadoraDAO.buscarPorCodigo(codigo);
        if (encontrado.isPresent() && !Objects.equals(encontrado.get().getIdComputadora(), idActual)) {
            throw new ValidacionException("El código de computadora ya está registrado.");
        }
    }
}
