package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Adicional;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.repository.AdicionalRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;

/**
 * Adicionais da locadora (só o dono): listar, cadastrar até 10 e alterar. Não há exclusão: o adicional é
 * desativado, para não quebrar os pedidos que já o têm (o pedido guarda o próprio retrato).
 */
@Service
public class AdicionalService {

    static final int LIMITE = 10;
    private static final int NOME_MINIMO = 2;
    private static final int NOME_MAXIMO = 40;
    private static final BigDecimal VALOR_MINIMO = new BigDecimal("0.01");
    private static final BigDecimal VALOR_MAXIMO = new BigDecimal("9999.99");

    private final AdicionalRepository adicionais;
    private final LocadoraRepository locadoras;

    public AdicionalService(AdicionalRepository adicionais, LocadoraRepository locadoras) {
        this.adicionais = adicionais;
        this.locadoras = locadoras;
    }

    @Transactional(readOnly = true)
    public List<AdicionalResponse> listar(Long locadoraId) {
        return adicionais.findByLocadoraIdOrderByOrdemAscIdAsc(locadoraId).stream().map(AdicionalResponse::de).toList();
    }

    @Transactional
    public AdicionalResponse criar(Long locadoraId, AdicionalRequest dados) {
        String nome = nomeValido(dados.nome());
        BigDecimal valor = valorValido(dados.valor());
        conferirCobranca(dados);
        // A trava na linha da locadora faz dois cadastros simultâneos contarem um depois do outro
        Locadora locadora = locadoras.travarPorId(locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
        long total = adicionais.countByLocadoraId(locadoraId);
        if (total >= LIMITE) {
            throw new RegraNegocioException("A locadora pode ter no máximo " + LIMITE
                    + " adicionais. Altere um que não usa mais.");
        }
        conferirNomeLivre(locadoraId, nome, null);
        Adicional novo = new Adicional(locadora, nome, valor, dados.cobranca(), !Boolean.FALSE.equals(dados.ativo()), (int) total);
        return AdicionalResponse.de(adicionais.save(novo));
    }

    @Transactional
    public AdicionalResponse alterar(Long locadoraId, Long id, AdicionalRequest dados) {
        String nome = nomeValido(dados.nome());
        BigDecimal valor = valorValido(dados.valor());
        conferirCobranca(dados);
        Adicional adicional = adicionais.findByIdAndLocadoraId(id, locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Adicional não encontrado"));
        conferirNomeLivre(locadoraId, nome, id);
        adicional.setNome(nome);
        adicional.setValor(valor);
        adicional.setCobranca(dados.cobranca());
        if (dados.ativo() != null) {
            adicional.setAtivo(dados.ativo());
        }
        return AdicionalResponse.de(adicional);
    }

    private static String nomeValido(String nome) {
        String limpo = nome == null ? "" : nome.trim();
        if (limpo.length() < NOME_MINIMO || limpo.length() > NOME_MAXIMO) {
            throw new RegraNegocioException("O nome do adicional precisa ter de 2 a 40 caracteres");
        }
        return limpo;
    }

    // Com 2 casas; mais casas que isso não é dinheiro
    private static BigDecimal valorValido(BigDecimal valor) {
        if (valor == null || valor.compareTo(VALOR_MINIMO) < 0 || valor.compareTo(VALOR_MAXIMO) > 0
                || valor.stripTrailingZeros().scale() > 2) {
            throw new RegraNegocioException("O valor vai de R$ 0,01 a R$ 9.999,99");
        }
        return valor.setScale(2);
    }

    private static void conferirCobranca(AdicionalRequest dados) {
        if (dados.cobranca() == null) {
            throw new RegraNegocioException("Escolha se a cobrança é por dia ou por aluguel");
        }
    }

    // Dois adicionais com o mesmo nome confundiriam o cliente na revisão
    private void conferirNomeLivre(Long locadoraId, String nome, Long ignorarId) {
        String chave = nome.toLowerCase(Locale.ROOT);
        boolean repetido = adicionais.findByLocadoraIdOrderByOrdemAscIdAsc(locadoraId).stream()
                .anyMatch(a -> !a.getId().equals(ignorarId) && a.getNome().toLowerCase(Locale.ROOT).equals(chave));
        if (repetido) {
            throw new RegraNegocioException("Já existe um adicional com este nome");
        }
    }
}
