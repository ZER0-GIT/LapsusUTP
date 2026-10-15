package pe.edu.utp.lapsusutp.model;

public class Computadora {

    private Long idComputadora;
    private Long idCategoriaPC;
    private String codigo;
    private String descripcion;
    private boolean habilitada = true;

    public Long getIdComputadora() {
        return idComputadora;
    }

    public void setIdComputadora(Long idComputadora) {
        this.idComputadora = idComputadora;
    }

    public Long getIdCategoriaPC() {
        return idCategoriaPC;
    }

    public void setIdCategoriaPC(Long idCategoriaPC) {
        this.idCategoriaPC = idCategoriaPC;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isHabilitada() {
        return habilitada;
    }

    public void setHabilitada(boolean habilitada) {
        this.habilitada = habilitada;
    }
}
