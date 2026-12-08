package pe.edu.utp.lapsusutp.backend;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.lapsusutp.service.ValidacionException;

@Service
public class PromocionService {
    private static final LocalDateTime SIN_FIN = LocalDateTime.of(9999, 1, 1, 0, 0);
    private final PromocionRepository repository;
    public PromocionService(PromocionRepository repository) { this.repository = repository; }
    @Transactional(readOnly = true) public List<Promocion> listar() { return repository.findAll(); }
    @Transactional public Promocion crear(Promocion promocion) { prepararVigencia(promocion); validar(promocion); return repository.save(promocion); }
    @Transactional public boolean actualizar(long id, Promocion datos) {
        prepararVigencia(datos);
        validar(datos);
        var existente = repository.findById(id);
        if (existente.isEmpty()) return false;
        Promocion p = existente.get();
        p.setNombre(datos.getNombre()); p.setRecargaMinima(datos.getRecargaMinima());
        p.setBonificacion(datos.getBonificacion()); p.setFechaInicio(datos.getFechaInicio());
        p.setFechaFin(datos.getFechaFin()); p.setActivo(datos.isActivo());
        return true;
    }
    @Transactional public boolean desactivar(long id) {
        var existente = repository.findById(id);
        existente.ifPresent(p -> p.setActivo(false));
        return existente.isPresent();
    }
    private void prepararVigencia(Promocion promocion) {
        if (promocion != null && promocion.getFechaFin() == null) {
            if (promocion.getFechaInicio() == null) promocion.setFechaInicio(LocalDateTime.now(ZoneOffset.UTC));
            promocion.setFechaFin(SIN_FIN);
        }
    }

    private void validar(Promocion p) {
        if (p == null || p.getNombre() == null || p.getNombre().isBlank() || p.getNombre().length() > 100
                || p.getRecargaMinima() == null || p.getRecargaMinima().compareTo(BigDecimal.ZERO) <= 0
                || p.getBonificacion() == null || p.getBonificacion().signum() < 0
                || p.getFechaInicio() == null || p.getFechaFin() == null || !p.getFechaFin().isAfter(p.getFechaInicio())) {
            throw new ValidacionException("Datos de promoción inválidos.");
        }
    }
}

