package pe.edu.utp.lapsusutp.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

public final class RelojPrueba extends Clock {

    private final AtomicReference<Instant> instante;
    private final ZoneId zona;

    public RelojPrueba() {
        this(new AtomicReference<>(Instant.parse("2026-10-01T12:00:00Z")), ZoneOffset.UTC);
    }

    private RelojPrueba(AtomicReference<Instant> instante, ZoneId zona) {
        this.instante = instante;
        this.zona = zona;
    }

    public void avanzar(Duration duracion) {
        instante.updateAndGet(actual -> actual.plus(duracion));
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return new RelojPrueba(instante, zona);
    }

    @Override
    public Instant instant() {
        return instante.get();
    }
}
