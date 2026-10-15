package pe.edu.utp.lapsusutp.service;

import pe.edu.utp.lapsusutp.dao.CategoriaPCDAO;
import pe.edu.utp.lapsusutp.dao.ComputadoraDAO;
import pe.edu.utp.lapsusutp.dao.SesionDAO;
import pe.edu.utp.lapsusutp.dao.UsuarioDAO;
import pe.edu.utp.lapsusutp.dto.SesionDTO;
import pe.edu.utp.lapsusutp.model.CategoriaPC;
import pe.edu.utp.lapsusutp.model.Computadora;
import pe.edu.utp.lapsusutp.model.EstadoSesion;
import pe.edu.utp.lapsusutp.model.Sesion;
import pe.edu.utp.lapsusutp.model.TipoSesion;
import pe.edu.utp.lapsusutp.model.Usuario;
import pe.edu.utp.lapsusutp.util.CalculadoraTiempo;
import pe.edu.utp.lapsusutp.util.CalculadoraTiempo.Calculo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

public final class SesionService {

    private final SesionDAO sesionDAO;
    private final UsuarioDAO usuarioDAO;
    private final ComputadoraDAO computadoraDAO;
    private final CategoriaPCDAO categoriaDAO;
    private final Clock clock;

    public SesionService(SesionDAO sesionDAO, UsuarioDAO usuarioDAO,
                         ComputadoraDAO computadoraDAO, CategoriaPCDAO categoriaDAO) {
        this(sesionDAO, usuarioDAO, computadoraDAO, categoriaDAO, Clock.systemUTC());
    }

    public SesionService(SesionDAO sesionDAO, UsuarioDAO usuarioDAO, ComputadoraDAO computadoraDAO,
                         CategoriaPCDAO categoriaDAO, Clock clock) {
        this.sesionDAO = Objects.requireNonNull(sesionDAO);
        this.usuarioDAO = Objects.requireNonNull(usuarioDAO);
        this.computadoraDAO = Objects.requireNonNull(computadoraDAO);
        this.categoriaDAO = Objects.requireNonNull(categoriaDAO);
        this.clock = Objects.requireNonNull(clock);
    }

    public SesionDTO iniciarLibre(long idComputadora, Long idCliente, long idOperador) throws SQLException {
        return iniciar(TipoSesion.LIBRE, idComputadora, idCliente, idOperador, null);
    }

    public SesionDTO iniciarProgramada(long idComputadora, Long idCliente, long idOperador,
                                      Duration duracion) throws SQLException {
        if (duracion == null || duracion.isNegative() || duracion.isZero()
                || duracion.getNano() != 0 || duracion.getSeconds() > 4_294_967_295L) {
            throw new ValidacionException("La duración debe ser positiva y expresarse en segundos enteros válidos.");
        }
        return iniciar(TipoSesion.PROGRAMADA, idComputadora, idCliente, idOperador, duracion);
    }

    public SesionDTO iniciarCuenta(long idComputadora, long idCliente, long idOperador) throws SQLException {
        Validaciones.id(idCliente);
        return iniciar(TipoSesion.CUENTA, idComputadora, idCliente, idOperador, null);
    }

    private SesionDTO iniciar(TipoSesion tipo, long idComputadora, Long idCliente,
                              long idOperador, Duration duracion) throws SQLException {
        Validaciones.id(idComputadora);
        if (idCliente != null) {
            Validaciones.id(idCliente);
        }
        personalAutorizado(idOperador);
        Usuario cliente = null;
        if (idCliente != null) {
            cliente = usuarioDAO.buscarPorIdParaActualizar(idCliente)
                    .orElseThrow(() -> new ValidacionException("El cliente no existe."));
            if (!cliente.isActivo() || !"CLIENTE".equals(cliente.getRol())) {
                throw new ValidacionException("Se requiere un cliente registrado y activo.");
            }
            if (sesionDAO.buscarVigentePorCliente(idCliente).isPresent()) {
                throw new ValidacionException("El cliente ya tiene una sesión vigente.");
            }
        }
        Computadora computadora = computadoraDAO.buscarPorIdParaActualizar(idComputadora)
                .orElseThrow(() -> new ValidacionException("La computadora no existe."));
        if (!computadora.isHabilitada()) {
            throw new ValidacionException("La computadora está deshabilitada.");
        }
        if (sesionDAO.buscarVigentePorComputadora(idComputadora).isPresent()) {
            throw new ValidacionException("La computadora ya tiene una sesión vigente.");
        }
        CategoriaPC categoria = categoriaDAO.buscarPorId(computadora.getIdCategoriaPC())
                .orElseThrow(() -> new ValidacionException("La categoría no existe."));
        if (!categoria.isActiva()) {
            throw new ValidacionException("La categoría está inactiva.");
        }

        Sesion sesion = new Sesion();
        sesion.setIdCliente(idCliente);
        sesion.setIdComputadora(idComputadora);
        sesion.setCreadaPor(idOperador);
        sesion.setTipo(tipo);
        sesion.setTarifaHoraAplicada(Validaciones.tarifa(categoria.getTarifaHora()));
        sesion.setIniciadaEn(ahora());
        sesion.setInicioTramoEn(sesion.getIniciadaEn());
        if (tipo == TipoSesion.PROGRAMADA) {
            sesion.setSegundosProgramados(duracion.getSeconds());
            BigDecimal contratado = CalculadoraTiempo.consumo(sesion.getTarifaHoraAplicada(), duracion.getSeconds())
                    .setScale(2, RoundingMode.HALF_UP);
            sesion.setMontoProgramado(Validaciones.tarifa(contratado));
        }
        BigDecimal presupuesto = tipo == TipoSesion.CUENTA ? presupuestoCuenta(sesion, cliente) : null;
        if (tipo == TipoSesion.CUENTA && CalculadoraTiempo.tiempoEquivalenteSaldo(
                presupuesto, sesion.getTarifaHoraAplicada()).isZero()) {
            throw new ValidacionException("No hay saldo disponible para un segundo de uso, considerando el consumo pendiente.");
        }
        try {
            sesion.setIdSesion(sesionDAO.registrar(sesion));
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                throw new ValidacionException("La computadora o el cliente ya tienen una sesión vigente.", exception);
            }
            throw exception;
        }
        return toDTO(sesion, CalculadoraTiempo.calcular(sesion, sesion.getIniciadaEn(), presupuesto));
    }

    public SesionDTO consultarPorId(long idSesion) throws SQLException {
        Contexto contexto = cargar(idSesion);
        return toDTO(contexto.sesion(), calcular(contexto));
    }

    public Optional<SesionDTO> consultarActivaPorComputadora(long idComputadora) throws SQLException {
        Validaciones.id(idComputadora);
        Optional<Sesion> vigente = sesionDAO.buscarVigentePorComputadora(idComputadora);
        if (vigente.isEmpty()) {
            return Optional.empty();
        }
        SesionDTO sesion = consultarPorId(vigente.get().getIdSesion());
        return sesion.estado() == EstadoSesion.FINALIZADA ? Optional.empty() : Optional.of(sesion);
    }

    public Duration consultarTiempoEfectivo(long idSesion) throws SQLException {
        return Duration.ofSeconds(consultarPorId(idSesion).segundosEfectivos());
    }

    public Duration consultarTiempoRestanteProgramada(long idSesion) throws SQLException {
        SesionDTO sesion = consultarPorId(idSesion);
        if (sesion.tipo() != TipoSesion.PROGRAMADA) {
            throw new ValidacionException("Se requiere una sesión PROGRAMADA.");
        }
        return Duration.ofSeconds(sesion.segundosRestantes());
    }

    public Duration consultarTiempoEquivalenteSaldo(long idSesion) throws SQLException {
        SesionDTO sesion = consultarPorId(idSesion);
        if (sesion.tipo() != TipoSesion.CUENTA) {
            throw new ValidacionException("Se requiere una sesión CUENTA.");
        }
        return Duration.ofSeconds(sesion.segundosRestantes());
    }

    public boolean debeFinalizarAutomaticamente(long idSesion) throws SQLException {
        return consultarPorId(idSesion).debeFinalizarAutomaticamente();
    }

    public SesionDTO pausar(long idSesion, long idOperador) throws SQLException {
        Validaciones.id(idSesion);
        Usuario operador = personalAutorizado(idOperador);
        Contexto contexto = cargar(idSesion);
        Sesion sesion = contexto.sesion();
        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw new ValidacionException("Solo puede pausarse una sesión ACTIVA.");
        }
        LocalDateTime ahora = ahora();
        Calculo calculo = CalculadoraTiempo.calcular(sesion, ahora, contexto.presupuesto());
        if (calculo.limiteAlcanzado()) {
            return cerrar(sesion, calculo, ahora);
        }
        acumular(sesion, calculo);
        sesion.setEstado(EstadoSesion.PAUSADA);
        sesion.setInicioTramoEn(null);
        sesion.setPausadaEn(ahora);
        sesion.setPausadaPor(idOperador);
        sesion.setRolPersonalPausa(operador.getRol());
        guardar(sesion);
        return toDTO(sesion, calculo);
    }

    public SesionDTO reanudar(long idSesion, long idOperador) throws SQLException {
        Validaciones.id(idSesion);
        personalAutorizado(idOperador);
        Contexto contexto = cargar(idSesion);
        Sesion sesion = contexto.sesion();
        if (sesion.getEstado() != EstadoSesion.PAUSADA) {
            throw new ValidacionException("Solo puede reanudarse una sesión PAUSADA.");
        }
        LocalDateTime ahora = ahora();
        Calculo calculo = CalculadoraTiempo.calcular(sesion, ahora, contexto.presupuesto());
        if (calculo.limiteAlcanzado()) {
            return cerrar(sesion, calculo, ahora);
        }
        sesion.setEstado(EstadoSesion.ACTIVA);
        sesion.setInicioTramoEn(ahora);
        guardar(sesion);
        return toDTO(sesion, calculo);
    }

    public SesionDTO finalizar(long idSesion, long idOperador) throws SQLException {
        Validaciones.id(idSesion);
        personalAutorizado(idOperador);
        Contexto contexto = cargar(idSesion);
        Sesion sesion = contexto.sesion();
        if (sesion.getEstado() == EstadoSesion.FINALIZADA) {
            return toDTO(sesion, calcular(contexto));
        }
        LocalDateTime ahora = ahora();
        return cerrar(sesion, CalculadoraTiempo.calcular(sesion, ahora, contexto.presupuesto()), ahora);
    }

    private Contexto cargar(long idSesion) throws SQLException {
        Validaciones.id(idSesion);
        Sesion referencia = sesionDAO.buscarPorId(idSesion)
                .orElseThrow(() -> new ValidacionException("La sesión no existe."));
        Usuario cliente = null;
        if (referencia.getTipo() == TipoSesion.CUENTA) {
            cliente = usuarioDAO.buscarPorIdParaActualizar(referencia.getIdCliente())
                    .orElseThrow(() -> new ValidacionException("El cliente no existe."));
        }
        Sesion sesion = sesionDAO.buscarPorIdParaActualizar(idSesion)
                .orElseThrow(() -> new ValidacionException("La sesión no existe."));
        return new Contexto(sesion, sesion.getTipo() == TipoSesion.CUENTA ? presupuestoCuenta(sesion, cliente) : null);
    }

    private BigDecimal presupuestoCuenta(Sesion sesion, Usuario cliente) throws SQLException {
        BigDecimal pendiente = BigDecimal.ZERO;
        for (Sesion anterior : sesionDAO.listarCuentaPendientePorClienteParaActualizar(cliente.getIdUsuario())) {
            if (!Objects.equals(anterior.getIdSesion(), sesion.getIdSesion())) {
                pendiente = pendiente.add(anterior.getConsumoAcumulado().subtract(anterior.getMontoCobrado()).max(BigDecimal.ZERO));
            }
        }
        return cliente.getSaldo().subtract(pendiente).add(sesion.getMontoCobrado()).max(BigDecimal.ZERO);
    }

    private Usuario personalAutorizado(long idOperador) throws SQLException {
        Validaciones.id(idOperador);
        Usuario usuario = usuarioDAO.buscarPorId(idOperador)
                .orElseThrow(() -> new ValidacionException("El operador no existe."));
        if (!usuario.isActivo() || !("ADMIN".equals(usuario.getRol()) || "OPERADOR".equals(usuario.getRol()))) {
            throw new ValidacionException("Se requiere personal ADMIN u OPERADOR activo.");
        }
        return usuario;
    }

    private Calculo calcular(Contexto contexto) {
        return CalculadoraTiempo.calcular(contexto.sesion(), ahora(), contexto.presupuesto());
    }

    private SesionDTO cerrar(Sesion sesion, Calculo calculo, LocalDateTime ahora) throws SQLException {
        acumular(sesion, calculo);
        sesion.setEstado(EstadoSesion.FINALIZADA);
        sesion.setInicioTramoEn(null);
        sesion.setFinalizadaEn(calculo.limiteAlcanzado() ? calculo.finLimite() : ahora);
        guardar(sesion);
        return toDTO(sesion, new Calculo(calculo.segundosEfectivos(),
                sesion.getTipo() == TipoSesion.LIBRE ? null : 0L,
                calculo.consumoAcumulado(), calculo.montoEstimado(), false, null));
    }

    private void acumular(Sesion sesion, Calculo calculo) {
        sesion.setSegundosEfectivos(calculo.segundosEfectivos());
        sesion.setConsumoAcumulado(calculo.consumoAcumulado());
    }

    private void guardar(Sesion sesion) throws SQLException {
        if (!sesionDAO.actualizarControl(sesion)) {
            throw new SQLException("No se pudo actualizar el control de la sesión.");
        }
    }

    private LocalDateTime ahora() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
    }

    private SesionDTO toDTO(Sesion sesion, Calculo calculo) {
        return new SesionDTO(sesion.getIdSesion(), sesion.getIdCliente(), sesion.getIdComputadora(),
                sesion.getTipo(), sesion.getEstado(), calculo.segundosEfectivos(), calculo.segundosRestantes(),
                sesion.getTarifaHoraAplicada(), calculo.consumoAcumulado(), calculo.montoEstimado(),
                sesion.getMontoCobrado(), calculo.limiteAlcanzado(), sesion.getIniciadaEn(), sesion.getFinalizadaEn());
    }

    private record Contexto(Sesion sesion, BigDecimal presupuesto) {
    }
}
