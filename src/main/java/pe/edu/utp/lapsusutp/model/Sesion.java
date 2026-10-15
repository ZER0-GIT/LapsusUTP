package pe.edu.utp.lapsusutp.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Sesion {

    private Long idSesion;
    private Long idCliente;
    private String rolCliente = "CLIENTE";
    private Long idComputadora;
    private Long creadaPor;
    private TipoSesion tipo;
    private EstadoSesion estado = EstadoSesion.ACTIVA;
    private BigDecimal tarifaHoraAplicada;
    private Long segundosProgramados;
    private BigDecimal montoProgramado;
    private long segundosEfectivos = 0;
    private BigDecimal consumoAcumulado = new BigDecimal("0.000000");
    private BigDecimal montoCobrado = new BigDecimal("0.00");
    private LocalDateTime iniciadaEn;
    private LocalDateTime inicioTramoEn;
    private LocalDateTime pausadaEn;
    private Long pausadaPor;
    private String rolPersonalPausa;
    private LocalDateTime finalizadaEn;

    public Long getIdSesion() {
        return idSesion;
    }

    public void setIdSesion(Long idSesion) {
        this.idSesion = idSesion;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Long idCliente) {
        this.idCliente = idCliente;
    }

    public String getRolCliente() {
        return rolCliente;
    }

    public void setRolCliente(String rolCliente) {
        this.rolCliente = rolCliente;
    }

    public Long getIdComputadora() {
        return idComputadora;
    }

    public void setIdComputadora(Long idComputadora) {
        this.idComputadora = idComputadora;
    }

    public Long getCreadaPor() {
        return creadaPor;
    }

    public void setCreadaPor(Long creadaPor) {
        this.creadaPor = creadaPor;
    }

    public TipoSesion getTipo() {
        return tipo;
    }

    public void setTipo(TipoSesion tipo) {
        this.tipo = tipo;
    }

    public EstadoSesion getEstado() {
        return estado;
    }

    public void setEstado(EstadoSesion estado) {
        this.estado = estado;
    }

    public BigDecimal getTarifaHoraAplicada() {
        return tarifaHoraAplicada;
    }

    public void setTarifaHoraAplicada(BigDecimal tarifaHoraAplicada) {
        this.tarifaHoraAplicada = tarifaHoraAplicada;
    }

    public Long getSegundosProgramados() {
        return segundosProgramados;
    }

    public void setSegundosProgramados(Long segundosProgramados) {
        this.segundosProgramados = segundosProgramados;
    }

    public BigDecimal getMontoProgramado() {
        return montoProgramado;
    }

    public void setMontoProgramado(BigDecimal montoProgramado) {
        this.montoProgramado = montoProgramado;
    }

    public long getSegundosEfectivos() {
        return segundosEfectivos;
    }

    public void setSegundosEfectivos(long segundosEfectivos) {
        this.segundosEfectivos = segundosEfectivos;
    }

    public BigDecimal getConsumoAcumulado() {
        return consumoAcumulado;
    }

    public void setConsumoAcumulado(BigDecimal consumoAcumulado) {
        this.consumoAcumulado = consumoAcumulado;
    }

    public BigDecimal getMontoCobrado() {
        return montoCobrado;
    }

    public void setMontoCobrado(BigDecimal montoCobrado) {
        this.montoCobrado = montoCobrado;
    }

    public LocalDateTime getIniciadaEn() {
        return iniciadaEn;
    }

    public void setIniciadaEn(LocalDateTime iniciadaEn) {
        this.iniciadaEn = iniciadaEn;
    }

    public LocalDateTime getInicioTramoEn() {
        return inicioTramoEn;
    }

    public void setInicioTramoEn(LocalDateTime inicioTramoEn) {
        this.inicioTramoEn = inicioTramoEn;
    }

    public LocalDateTime getPausadaEn() {
        return pausadaEn;
    }

    public void setPausadaEn(LocalDateTime pausadaEn) {
        this.pausadaEn = pausadaEn;
    }

    public Long getPausadaPor() {
        return pausadaPor;
    }

    public void setPausadaPor(Long pausadaPor) {
        this.pausadaPor = pausadaPor;
    }

    public String getRolPersonalPausa() {
        return rolPersonalPausa;
    }

    public void setRolPersonalPausa(String rolPersonalPausa) {
        this.rolPersonalPausa = rolPersonalPausa;
    }

    public LocalDateTime getFinalizadaEn() {
        return finalizadaEn;
    }

    public void setFinalizadaEn(LocalDateTime finalizadaEn) {
        this.finalizadaEn = finalizadaEn;
    }
}
