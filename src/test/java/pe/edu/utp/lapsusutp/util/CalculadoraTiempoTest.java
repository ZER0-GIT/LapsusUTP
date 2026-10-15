package pe.edu.utp.lapsusutp.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.edu.utp.lapsusutp.model.EstadoSesion;
import pe.edu.utp.lapsusutp.model.Sesion;
import pe.edu.utp.lapsusutp.model.TipoSesion;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CalculadoraTiempoTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 10, 1, 12, 0);

    @ParameterizedTest
    @CsvSource({"3,0,0.000000", "3,1,0.000833", "3,2,0.001667", "3,3600,3.000000", "7,514,0.999444", "8,90,0.200000"})
    void calculaConsumoDecimal(String tarifa, long segundos, String esperado) {
        assertEquals(new BigDecimal(esperado), CalculadoraTiempo.consumo(new BigDecimal(tarifa), segundos));
    }

    @ParameterizedTest
    @CsvSource({"2.50,3,3000", "1,7,514", "0,3,0", "-1,3,0", "0.000001,3,0"})
    void calculaTiempoFinanciableSinExcederSaldo(String saldo, String tarifa, long segundos) {
        assertEquals(Duration.ofSeconds(segundos),
                CalculadoraTiempo.tiempoEquivalenteSaldo(new BigDecimal(saldo), new BigDecimal(tarifa)));
    }

    @Test
    void calculaSobreElTotalSinSumarRedondeosPorSegundo() {
        assertEquals(new BigDecimal("3.000000"), CalculadoraTiempo.consumo(new BigDecimal("3"), 3600));
        assertNotEquals(CalculadoraTiempo.consumo(new BigDecimal("3"), 1).multiply(new BigDecimal("3600")),
                CalculadoraTiempo.consumo(new BigDecimal("3"), 3600));
    }

    @Test
    void ignoraTiempoPausado() {
        Sesion sesion = sesion(TipoSesion.PROGRAMADA);
        sesion.setEstado(EstadoSesion.PAUSADA);
        sesion.setInicioTramoEn(null);
        sesion.setPausadaEn(INICIO.plusSeconds(120));
        sesion.setSegundosEfectivos(120);
        var calculo = CalculadoraTiempo.calcular(sesion, INICIO.plusDays(1), null);
        assertEquals(120, calculo.segundosEfectivos());
        assertEquals(480L, calculo.segundosRestantes());
        assertEquals(new BigDecimal("0.100000"), calculo.consumoAcumulado());
    }

    @Test
    void programaCierreEnElLimiteAunqueLaConsultaLlegueTarde() {
        var calculo = CalculadoraTiempo.calcular(sesion(TipoSesion.PROGRAMADA), INICIO.plusHours(2), null);
        assertEquals(600, calculo.segundosEfectivos());
        assertEquals(0L, calculo.segundosRestantes());
        assertEquals(INICIO.plusSeconds(600), calculo.finLimite());
        assertTrue(calculo.limiteAlcanzado());
    }

    @Test
    void cierreAnticipadoPierdeTiempoSobranteSinReducirContrato() {
        Sesion sesion = sesion(TipoSesion.PROGRAMADA);
        sesion.setEstado(EstadoSesion.FINALIZADA);
        sesion.setInicioTramoEn(null);
        sesion.setSegundosEfectivos(60);
        var calculo = CalculadoraTiempo.calcular(sesion, INICIO.plusHours(1), null);
        assertEquals(new BigDecimal("0.050000"), calculo.consumoAcumulado());
        assertEquals(new BigDecimal("0.50"), calculo.montoEstimado());
        assertEquals(0L, calculo.segundosRestantes());
        assertFalse(calculo.limiteAlcanzado());
    }

    @Test
    void limitaCuentaAlPresupuestoYConservaSegundosYaRegistrados() {
        Sesion sesion = sesion(TipoSesion.CUENTA);
        sesion.setTarifaHoraAplicada(new BigDecimal("7.00"));
        var calculo = CalculadoraTiempo.calcular(sesion, INICIO.plusDays(1), new BigDecimal("1.00"));
        assertEquals(514, calculo.segundosEfectivos());
        assertEquals(new BigDecimal("0.999444"), calculo.consumoAcumulado());
        assertTrue(calculo.limiteAlcanzado());
        sesion.setSegundosEfectivos(100);
        assertEquals(100, CalculadoraTiempo.calcular(sesion, INICIO.plusDays(1), BigDecimal.ZERO).segundosEfectivos());
    }

    @Test
    void rechazaTiempoNegativoTarifaInvalidaYRetrocesoDeReloj() {
        assertThrows(IllegalArgumentException.class, () -> CalculadoraTiempo.consumo(BigDecimal.ONE, -1));
        assertThrows(IllegalArgumentException.class, () -> CalculadoraTiempo.consumo(BigDecimal.ZERO, 1));
        assertThrows(IllegalArgumentException.class, () -> CalculadoraTiempo.tiempoEquivalenteSaldo(null, BigDecimal.ONE));
        assertThrows(IllegalStateException.class,
                () -> CalculadoraTiempo.calcular(sesion(TipoSesion.LIBRE), INICIO.minusSeconds(1), null));
    }

    private Sesion sesion(TipoSesion tipo) {
        Sesion sesion = new Sesion();
        sesion.setTipo(tipo);
        sesion.setTarifaHoraAplicada(new BigDecimal("3.00"));
        sesion.setIniciadaEn(INICIO);
        sesion.setInicioTramoEn(INICIO);
        if (tipo == TipoSesion.PROGRAMADA) {
            sesion.setSegundosProgramados(600L);
            sesion.setMontoProgramado(new BigDecimal("0.50"));
        }
        return sesion;
    }
}
