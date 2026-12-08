package pe.edu.utp.lapsusutp.service;

import pe.edu.utp.lapsusutp.dao.ListadoComputadorasJdbc;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;

import java.util.List;
import java.util.Map;

public final class ListadoComputadorasService {
    public record Listado(List<Computadora> computadoras, Map<Long, CategoriaPC> categorias) { }

    public Listado consultar() {
        return new ListadoComputadorasJdbc().consultar();
    }
}
