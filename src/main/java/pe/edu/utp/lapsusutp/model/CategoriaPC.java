package pe.edu.utp.lapsusutp.model;

import java.math.BigDecimal;

public class CategoriaPC {

    private Long idCategoriaPC;
    private String nombre;
    private BigDecimal tarifaHora;
    private boolean activa = true;

    public Long getIdCategoriaPC() {
        return idCategoriaPC;
    }

    public void setIdCategoriaPC(Long idCategoriaPC) {
        this.idCategoriaPC = idCategoriaPC;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getTarifaHora() {
        return tarifaHora;
    }

    public void setTarifaHora(BigDecimal tarifaHora) {
        this.tarifaHora = tarifaHora;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }
}
