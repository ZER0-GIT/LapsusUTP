package pe.edu.utp.lapsusutp.service;

import pe.edu.utp.lapsusutp.dao.CategoriaPCDAO;
import pe.edu.utp.lapsusutp.dto.CategoriaPCDatosDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class CategoriaPCService {

    private final CategoriaPCDAO categoriaDAO;

    public CategoriaPCService(CategoriaPCDAO categoriaDAO) {
        this.categoriaDAO = Objects.requireNonNull(categoriaDAO);
    }

    public long registrar(CategoriaPCDatosDTO datos) throws SQLException {
        CategoriaPC categoria = validarDatos(datos);
        comprobarNombreDisponible(categoria.getNombre(), null);
        try {
            return categoriaDAO.registrar(categoria);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("El nombre de categoría ya está registrado.", exception);
            }
            throw exception;
        }
    }

    public Optional<CategoriaPC> buscarPorId(long idCategoriaPC) throws SQLException {
        Validaciones.id(idCategoriaPC);
        return categoriaDAO.buscarPorId(idCategoriaPC);
    }

    public List<CategoriaPC> listar() throws SQLException {
        return categoriaDAO.listar();
    }

    public boolean actualizar(long idCategoriaPC, CategoriaPCDatosDTO datos) throws SQLException {
        Validaciones.id(idCategoriaPC);
        CategoriaPC categoria = validarDatos(datos);
        Optional<CategoriaPC> existente = categoriaDAO.buscarPorId(idCategoriaPC);
        if (existente.isEmpty()) {
            return false;
        }
        comprobarNombreDisponible(categoria.getNombre(), idCategoriaPC);
        categoria.setIdCategoriaPC(idCategoriaPC);
        categoria.setActiva(existente.get().isActiva());
        try {
            return categoriaDAO.actualizar(categoria);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("El nombre de categoría ya está registrado.", exception);
            }
            throw exception;
        }
    }

    public boolean desactivar(long idCategoriaPC) throws SQLException {
        Validaciones.id(idCategoriaPC);
        return categoriaDAO.desactivar(idCategoriaPC);
    }

    private CategoriaPC validarDatos(CategoriaPCDatosDTO datos) {
        if (datos == null) {
            throw new ValidacionException("Los datos de la categoría son obligatorios.");
        }
        CategoriaPC categoria = new CategoriaPC();
        categoria.setNombre(Validaciones.texto(datos.nombre(), 50, "Nombre de categoría"));
        categoria.setTarifaHora(Validaciones.tarifa(datos.tarifaHora()));
        return categoria;
    }

    private void comprobarNombreDisponible(String nombre, Long idActual) throws SQLException {
        Optional<CategoriaPC> encontrado = categoriaDAO.buscarPorNombre(nombre);
        if (encontrado.isPresent() && !Objects.equals(encontrado.get().getIdCategoriaPC(), idActual)) {
            throw new ValidacionException("El nombre de categoría ya está registrado.");
        }
    }
}
