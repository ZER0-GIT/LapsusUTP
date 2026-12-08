package pe.edu.utp.lapsusutp.backend;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.lapsusutp.service.ValidacionException;

@Service
public class BilleteraService {
    private final BilleteraRepository repository;
    private final PromocionRepository promociones;
    public BilleteraService(BilleteraRepository repository, PromocionRepository promociones) {
        this.repository = repository; this.promociones = promociones;
    }
    public record Recarga(long idCliente, BigDecimal monto, String metodo, Long idPromocion) { }
    public record Oferta(long id, String nombre, BigDecimal bonificacion) { }

    @Transactional(readOnly = true)
    public java.util.Optional<Oferta> mejorPromocion(BigDecimal monto) {
        if (monto == null || monto.signum() <= 0 || monto.scale() > 2) return java.util.Optional.empty();
        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);
        return promociones.findAll().stream()
                .filter(p -> aplicable(p, monto, ahora) && p.getBonificacion().signum() > 0)
                .sorted(java.util.Comparator.comparing(Promocion::getBonificacion).reversed()
                        .thenComparing(Promocion::getIdPromocion))
                .findFirst()
                .map(p -> new Oferta(p.getIdPromocion(), p.getNombre(), p.getBonificacion()));
    }

    private boolean aplicable(Promocion promocion, BigDecimal monto, LocalDateTime ahora) {
        return promocion.isActivo() && !ahora.isBefore(promocion.getFechaInicio())
                && ahora.isBefore(promocion.getFechaFin()) && monto.compareTo(promocion.getRecargaMinima()) >= 0;
    }

    @Transactional
    public long recargar(Recarga datos) {
        if (datos.idCliente() <= 0 || datos.monto() == null || datos.monto().signum() <= 0 || datos.monto().scale() > 2
                || datos.monto().compareTo(new BigDecimal("9999999999.99")) > 0
                || !("EFECTIVO".equals(datos.metodo()) || "TRANSFERENCIA".equals(datos.metodo()))) {
            throw new ValidacionException("Datos de recarga inválidos.");
        }
        if (repository.bloquearCliente(datos.idCliente()).isEmpty()) throw new ValidacionException("El cliente no existe o está inactivo.");
        BigDecimal bono = BigDecimal.ZERO;
        if (datos.idPromocion() != null) {
            Promocion promocion = promociones.findById(datos.idPromocion()).orElseThrow(() -> new ValidacionException("La promoción no existe."));
            LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);
            if (!aplicable(promocion, datos.monto(), ahora)) throw new ValidacionException("La promoción no es aplicable.");
            bono = promocion.getBonificacion();
        }
        long pago = repository.registrarPago(datos.idCliente(), datos.monto(), bono, datos.metodo(), datos.idPromocion());
        repository.sumarSaldo(datos.idCliente(), datos.monto().add(bono));
        repository.registrarMovimiento(datos.idCliente(), pago, "RECARGA", datos.monto());
        if (bono.signum() > 0) repository.registrarMovimiento(datos.idCliente(), pago, "BONIFICACION", bono);
        return pago;
    }
}
