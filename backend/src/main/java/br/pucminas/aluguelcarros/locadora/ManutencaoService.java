package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.LembreteManutencao;
import br.pucminas.aluguelcarros.regras.VencimentoManutencao;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.LembreteManutencaoRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository.KmDoCarro;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Lembretes de manutenção do carro (dono e atendente). Sempre filtrado pela locadora do token. */
@Service
public class ManutencaoService {

    private static final int DESCRICAO_MAXIMA = 80;

    // Abertos antes dos concluídos; entre os abertos, a data limite mais próxima primeiro (sem data, depois);
    // entre os concluídos, o mais recente primeiro
    private static final Comparator<LembreteManutencao> ORDEM = Comparator
            .comparing((LembreteManutencao l) -> l.getConcluidoEm() != null)
            .thenComparing(LembreteManutencao::getDataLimite, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(LembreteManutencao::getConcluidoEm, Comparator.nullsFirst(Comparator.reverseOrder()))
            .thenComparing(LembreteManutencao::getId);

    private final LembreteManutencaoRepository lembretes;
    private final AutomovelRepository automoveis;
    private final PedidoRepository pedidos;
    private final Clock relogio;

    public ManutencaoService(LembreteManutencaoRepository lembretes, AutomovelRepository automoveis,
            PedidoRepository pedidos, Clock relogio) {
        this.lembretes = lembretes;
        this.automoveis = automoveis;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public ManutencaoResponse listar(UsuarioLogado logado, Long automovelId) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        Integer km = kmAtual(carro.getId());
        LocalDate hoje = LocalDate.now(relogio);
        List<LembreteResponse> lista = lembretes.findByAutomovelId(carro.getId()).stream()
                .sorted(ORDEM).map(l -> LembreteResponse.de(l, hoje, km)).toList();
        return new ManutencaoResponse(km, lista);
    }

    @Transactional
    public LembreteResponse criar(UsuarioLogado logado, Long automovelId, LembreteRequest dados) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        String descricao = dados.descricao() == null ? "" : dados.descricao().trim();
        if (descricao.length() > DESCRICAO_MAXIMA) {
            throw new RegraNegocioException("A descrição pode ter até 80 caracteres");
        }
        if (dados.dataLimite() == null && dados.kmLimite() == null) {
            throw new RegraNegocioException("Informe a data limite ou o km limite");
        }
        if (dados.kmLimite() != null && dados.kmLimite() <= 0) {
            throw new RegraNegocioException("O km limite precisa ser maior que zero");
        }
        LembreteManutencao lembrete = new LembreteManutencao(carro, dados.tipo(),
                descricao.isEmpty() ? null : descricao, dados.dataLimite(), dados.kmLimite(),
                LocalDateTime.now(relogio));
        return LembreteResponse.de(lembretes.save(lembrete), LocalDate.now(relogio), kmAtual(carro.getId()));
    }

    /** Marca como concluído agora. Concluir de novo não muda a data. */
    @Transactional
    public LembreteResponse concluir(UsuarioLogado logado, Long automovelId, Long lembreteId) {
        LembreteManutencao lembrete = lembreteDoCarro(logado, automovelId, lembreteId);
        if (lembrete.getConcluidoEm() == null) {
            lembrete.setConcluidoEm(LocalDateTime.now(relogio));
        }
        return LembreteResponse.de(lembrete, LocalDate.now(relogio), kmAtual(automovelId));
    }

    @Transactional
    public void remover(UsuarioLogado logado, Long automovelId, Long lembreteId) {
        lembretes.delete(lembreteDoCarro(logado, automovelId, lembreteId));
    }

    /** Resumo do dia: quantos lembretes abertos dos carros ativos da locadora estão vencendo. */
    @Transactional(readOnly = true)
    public long contarVencendo(Long locadoraId) {
        return vencendoPorCarro(locadoraId).values().stream().mapToLong(Long::longValue).sum();
    }

    /**
     * Quantos lembretes abertos estão vencendo em cada carro ativo da locadora (carro sem nenhum fica fora do mapa).
     * Duas consultas (os lembretes que podem vencer e o km atual de todos os carros), sem uma por carro. A mesma
     * conta do resumo do dia, para a Frota mostrar qual carro tem o aviso.
     */
    @Transactional(readOnly = true)
    public Map<Long, Long> vencendoPorCarro(Long locadoraId) {
        LocalDate hoje = LocalDate.now(relogio);
        List<LembreteManutencaoRepository.LembreteAberto> abertos = lembretes.abertosQuePodemVencer(locadoraId,
                hoje.plusDays(VencimentoManutencao.DIAS_DE_AVISO));
        if (abertos.isEmpty()) {
            return Map.of();
        }
        boolean precisaDoKm = abertos.stream().anyMatch(l -> l.getKmLimite() != null);
        Map<Long, Integer> kmPorCarro = !precisaDoKm ? Map.of()
                : pedidos.kmDosCarros(locadoraId).stream().collect(Collectors.toMap(KmDoCarro::getAutomovelId,
                        k -> VencimentoManutencao.kmAtual(k.getMaiorRetirada(), k.getMaiorDevolucao())));
        return abertos.stream()
                .filter(l -> VencimentoManutencao.vencendo(l.getDataLimite(), l.getKmLimite(), hoje,
                        kmPorCarro.get(l.getAutomovelId())))
                .collect(Collectors.groupingBy(LembreteManutencaoRepository.LembreteAberto::getAutomovelId,
                        Collectors.counting()));
    }

    private Integer kmAtual(Long automovelId) {
        return pedidos.kmDoCarro(automovelId)
                .map(k -> VencimentoManutencao.kmAtual(k.getMaiorRetirada(), k.getMaiorDevolucao()))
                .orElse(null);
    }

    private LembreteManutencao lembreteDoCarro(UsuarioLogado logado, Long automovelId, Long lembreteId) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        return lembretes.findByIdAndAutomovelId(lembreteId, carro.getId())
                .orElseThrow(() -> new NaoEncontradoException("Lembrete não encontrado"));
    }

    // Carro de outra locadora responde 404, igual a um id que não existe
    private Automovel carroDaLocadora(UsuarioLogado logado, Long id) {
        return automoveis.findByIdAndLocadoraId(id, logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
    }
}
