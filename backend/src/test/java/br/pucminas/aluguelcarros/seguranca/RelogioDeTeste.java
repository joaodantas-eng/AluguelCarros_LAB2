package br.pucminas.aluguelcarros.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** Relógio dos testes: começa no "agora" real e pode ser adiantado ou atrasado. */
public class RelogioDeTeste extends Clock {

    private final ZoneId zona;
    private volatile Duration deslocamento = Duration.ZERO;

    public RelogioDeTeste(ZoneId zona) {
        this.zona = zona;
    }

    public void deslocar(Duration deslocamento) {
        this.deslocamento = deslocamento;
    }

    public void voltarAoNormal() {
        this.deslocamento = Duration.ZERO;
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        RelogioDeTeste outro = new RelogioDeTeste(zone);
        outro.deslocar(deslocamento);
        return outro;
    }

    @Override
    public Instant instant() {
        return Instant.now().plus(deslocamento);
    }
}
