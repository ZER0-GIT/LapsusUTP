package pe.edu.utp.lapsusutp.util;

import pe.edu.utp.lapsusutp.model.EstadoSesion;
import pe.edu.utp.lapsusutp.model.Sesion;
import pe.edu.utp.lapsusutp.model.TipoSesion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

public final class CalculadoraTiempo {

    private static final BigDecimal SEGUNDOS_POR_HORA = new BigDecimal("3600");

    private CalculadoraTiempo() {
    }

    public static BigDecimal consumo(BigDecimal tarifaHora, long segundos) {
        validarTarifa(tarifaHora);
        if (segundos < 0) {
            throw new IllegalArgumentException("El tiempo efectivo no puede ser negativo.");
        }
        return tarifaHora.multiply(BigDecimal.valueOf(segundos))
                .divide(SEGUNDOS_POR_HORA, 6, RoundingMode.HALF_UP);
    }

    public static Duration tiempoEquivalenteSaldo(BigDecimal saldo, BigDecimal tarifaHora) {
        validarTarifa(tarifaHora);
        if (saldo == null) {
            throw new IllegalArgumentException("El saldo es obligatorio.");
        }
        if (saldo.signum() <= 0) {
            return Duration.ZERO;
        }
        long segundos = saldo.multiply(SEGUNDOS_POR_HORA)
                .divide(tarifaHora, 0, RoundingMode.DOWN).longValueExact();
        return Duration.ofSeconds(segundos);
    }

    public static Calculo calcular(Sesion sesion, LocalDateTime ahora, BigDecimal presupuestoCuenta) {
        long acumulados = sesion.getSegundosEfectivos();
        if (sesion.getEstado() == EstadoSesion.ACTIVA) {
            Duration tramo = Duration.between(sesion.getInicioTramoEn(), ahora);
            if (tramo.isNegative()) {
                throw new IllegalStateException("El reloj del servidor precede al inicio del tramo.");
            }
            acumulados = Math.addExact(acumulados, tramo.getSeconds());
        }

        BigDecimal anterior = sesion.getConsumoAcumulado().signum() == 0
                ? consumo(sesion.getTarifaHoraAplicada(), sesion.getSegundosEfectivos())
                : sesion.getConsumoAcumulado();
        Long limite = switch (sesion.getTipo()) {
            case LIBRE -> null;
            case PROGRAMADA -> sesion.getSegundosProgramados();
            case CUENTA -> sesion.getSegundosEfectivos() + tiempoEquivalenteSaldo(
                    presupuestoCuenta.subtract(anterior).max(BigDecimal.ZERO),
                    sesion.getTarifaHoraAplicada()).getSeconds();
        };
        long efectivos = limite == null ? acumulados : Math.min(acumulados, limite);
        Long restantes = limite == null ? null
                : sesion.getEstado() == EstadoSesion.FINALIZADA ? 0L : Math.max(0, limite - efectivos);
        BigDecimal nominal = consumo(sesion.getTarifaHoraAplicada(), sesion.getSegundosEfectivos());
        BigDecimal consumo = anterior.compareTo(nominal) == 0
                ? consumo(sesion.getTarifaHoraAplicada(), efectivos)
                : anterior.add(consumo(sesion.getTarifaHoraAplicada(), efectivos - sesion.getSegundosEfectivos()));
        BigDecimal estimado = sesion.getTipo() == TipoSesion.PROGRAMADA
                ? sesion.getMontoProgramado() : consumo.setScale(2, RoundingMode.HALF_UP);
        boolean vencida = sesion.getEstado() != EstadoSesion.FINALIZADA && limite != null && efectivos >= limite;
        LocalDateTime finLimite = null;
        if (vencida) {
            finLimite = sesion.getEstado() == EstadoSesion.ACTIVA
                    ? sesion.getInicioTramoEn().plusSeconds(Math.max(0, limite - sesion.getSegundosEfectivos()))
                    : sesion.getPausadaEn();
        }
        return new Calculo(efectivos, restantes, consumo, estimado, vencida, finLimite);
    }

    private static void validarTarifa(BigDecimal tarifa) {
        if (tarifa == null || tarifa.signum() <= 0) {
            throw new IllegalArgumentException("La tarifa por hora debe ser positiva.");
        }
    }

    public record Calculo(long segundosEfectivos, Long segundosRestantes,
                          BigDecimal consumoAcumulado, BigDecimal montoEstimado,
                          boolean limiteAlcanzado, LocalDateTime finLimite) {
    }
}
