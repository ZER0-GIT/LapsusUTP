package pe.edu.utp.lapsusutp.dto;

import pe.edu.utp.lapsusutp.model.EstadoSesion;
import pe.edu.utp.lapsusutp.model.TipoSesion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SesionDTO(Long idSesion, Long idCliente, Long idComputadora,
                        TipoSesion tipo, EstadoSesion estado, long segundosEfectivos,
                        Long segundosRestantes, BigDecimal tarifaHoraAplicada,
                        BigDecimal consumoAcumulado, BigDecimal montoEstimado,
                        BigDecimal montoCobrado, boolean debeFinalizarAutomaticamente,
                        LocalDateTime iniciadaEn, LocalDateTime finalizadaEn) {
}
