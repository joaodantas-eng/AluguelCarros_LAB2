package br.pucminas.aluguelcarros.locadora;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.midia.FotoAutomovelRepository;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;

/** Calcula os primeiros passos da locadora (tudo filtrado pela locadora do token). */
@Service
public class PrimeirosPassosService {

    private final LocadoraRepository locadoras;
    private final AutomovelRepository automoveis;
    private final FotoAutomovelRepository fotos;

    public PrimeirosPassosService(LocadoraRepository locadoras, AutomovelRepository automoveis,
            FotoAutomovelRepository fotos) {
        this.locadoras = locadoras;
        this.automoveis = automoveis;
        this.fotos = fotos;
    }

    @Transactional(readOnly = true)
    public PrimeirosPassosResponse buscar(Long locadoraId) {
        Locadora l = locadora(locadoraId);
        List<PrimeirosPassosResponse.Passo> passos = List.of(
                new PrimeirosPassosResponse.Passo("LOGO", l.getLogoTipo() != null),
                new PrimeirosPassosResponse.Passo("WHATSAPP", l.getWhatsapp() != null && !l.getWhatsapp().isBlank()),
                new PrimeirosPassosResponse.Passo("PRIMEIRO_CARRO", automoveis.existsByLocadoraIdAndAtivoTrue(locadoraId)),
                new PrimeirosPassosResponse.Passo("FOTOS", fotos.existsByAutomovelLocadoraId(locadoraId)),
                new PrimeirosPassosResponse.Passo("CONFIGURACOES", l.isConfiguracoesRevisadas()));
        int feitos = (int) passos.stream().filter(PrimeirosPassosResponse.Passo::feito).count();
        return new PrimeirosPassosResponse(passos, feitos, passos.size(), l.isPrimeirosPassosOcultos());
    }

    @Transactional
    public void ocultar(Long locadoraId) {
        Locadora l = locadora(locadoraId);
        l.setPrimeirosPassosOcultos(true);
        locadoras.save(l);
    }

    private Locadora locadora(Long locadoraId) {
        return locadoras.findById(locadoraId).orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
    }
}
