package pe.edu.utp.lapsusutp.backend;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "promocion")
public class Promocion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long idPromocion;
    private String nombre;
    private BigDecimal recargaMinima;
    private BigDecimal bonificacion;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private boolean activo;
    public Long getIdPromocion() { return idPromocion; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getRecargaMinima() { return recargaMinima; }
    public void setRecargaMinima(BigDecimal valor) { recargaMinima = valor; }
    public BigDecimal getBonificacion() { return bonificacion; }
    public void setBonificacion(BigDecimal valor) { bonificacion = valor; }
    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fecha) { fechaInicio = fecha; }
    public LocalDateTime getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDateTime fecha) { fechaFin = fecha; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
