package br.pucminas.aluguelcarros.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** Relógio dos testes: começa no "agora" real e pode ser adiantado, atrasado ou parado num instante. */
public class RelogioDeTeste extends Clock {

    private final ZoneId zona;
    private volatile Duration deslocamento = Duration.ZERO;
    private volatile Instant parado;

    public RelogioDeTeste(ZoneId zona) {
        this.zona = zona;
    }

    public void deslocar(Duration deslocamento) {
        this.deslocamento = deslocamento;
    }

    /** Para o relógio neste instante (até voltarAoNormal). */
    public void parar(Instant instante) {
        this.parado = instante;
    }

    public void voltarAoNormal() {
        this.deslocamento = Duration.ZERO;
        this.parado = null;
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        RelogioDeTeste outro = new RelogioDeTeste(zone);
        outro.deslocar(deslocamento);
        outro.parado = parado;
        return outro;
    }

    @Override
    public Instant instant() {
        Instant instante = parado;
        return instante != null ? instante : Instant.now().plus(deslocamento);
    }
}
