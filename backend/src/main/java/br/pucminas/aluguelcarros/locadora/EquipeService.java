package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.comum.Restricoes;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.regras.Senha;
import br.pucminas.aluguelcarros.regras.SenhaProvisoria;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.ValidadorDeSessao;

/**
 * Equipe da locadora: o dono lista, cadastra atendentes, desativa ou reativa quem não é dono e gera
 * senha provisória para atendente.
 */
@Service
public class EquipeService {

    private static final String EMAIL_REPETIDO = "Já existe alguém da equipe com este e-mail";

    // Algo@algo.algo, sem espaço (a confirmação de verdade é a pessoa conseguir entrar)
    private static final Pattern FORMATO_EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    // O dono primeiro; depois por nome
    private static final Comparator<Funcionario> ORDEM = Comparator
            .comparing((Funcionario f) -> f.getPapel() != PapelFuncionario.DONO)
            .thenComparing(f -> f.getNome().toLowerCase(Locale.ROOT))
            .thenComparing(Funcionario::getId);

    private final FuncionarioRepository funcionarios;
    private final LocadoraRepository locadoras;
    private final PasswordEncoder encoder;
    private final ValidadorDeSessao sessoes;
    private final Clock relogio;

    public EquipeService(FuncionarioRepository funcionarios, LocadoraRepository locadoras, PasswordEncoder encoder,
            ValidadorDeSessao sessoes, Clock relogio) {
        this.funcionarios = funcionarios;
        this.locadoras = locadoras;
        this.encoder = encoder;
        this.sessoes = sessoes;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<MembroEquipeResponse> listar(Long locadoraId) {
        return funcionarios.findByLocadoraId(locadoraId).stream().sorted(ORDEM).map(MembroEquipeResponse::de).toList();
    }

    /** Cadastra um atendente. O e-mail é gravado em minúsculas e não pode existir em nenhuma locadora. */
    @Transactional
    public MembroEquipeResponse cadastrar(Long locadoraId, NovoAtendenteRequest dados) {
        String email = dados.email().trim().toLowerCase(Locale.ROOT);
        if (!FORMATO_EMAIL.matcher(email).matches()) {
            throw new RegraNegocioException("E-mail inválido");
        }
        Senha.conferirNova(dados.senha());
        if (funcionarios.buscarPorEmail(email).isPresent()) {
            throw new RegraNegocioException(EMAIL_REPETIDO);
        }
        Locadora locadora = locadoras.findById(locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
        Funcionario atendente = new Funcionario();
        atendente.setNome(dados.nome().trim());
        atendente.setEmail(email);
        atendente.setPapel(PapelFuncionario.ATENDENTE);
        atendente.setSenha(encoder.encode(dados.senha()));
        atendente.setLocadora(locadora);
        try {
            return MembroEquipeResponse.de(funcionarios.saveAndFlush(atendente));
        } catch (DataIntegrityViolationException e) {
            // Dois cadastros do mesmo e-mail ao mesmo tempo: o índice único do banco recusa o segundo.
            // Qualquer outra restrição violada é um erro de verdade, não "e-mail repetido"
            if (Restricoes.violou(e, "uk_funcionarios_email")) {
                throw new RegraNegocioException(EMAIL_REPETIDO);
            }
            throw e;
        }
    }

    /**
     * Ativa ou desativa alguém da equipe da própria locadora. Desativar derruba na hora os tokens já
     * emitidos, inclusive os do mesmo segundo (encerrarSessoes), e o ValidadorDeSessao recusa quem está
     * inativo; a entrada dele no cache é trocada pela situação nova nas duas direções.
     */
    @Transactional
    public MembroEquipeResponse mudarAtivo(Long locadoraId, Long funcionarioId, boolean ativo) {
        Funcionario funcionario = funcionarios.findByIdAndLocadoraId(funcionarioId, locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Pessoa da equipe não encontrada"));
        if (!ativo && funcionario.getPapel() == PapelFuncionario.DONO) {
            throw new RegraNegocioException("O dono não pode ser desativado");
        }
        boolean mudou = funcionario.isAtivo() != ativo;
        if (mudou && !ativo) {
            funcionario.encerrarSessoes(LocalDateTime.now(relogio));
        }
        funcionario.setAtivo(ativo);
        if (mudou) {
            sessoes.ativoMudou(funcionario);
        }
        return MembroEquipeResponse.de(funcionario);
    }

    /**
     * Senha provisória para um atendente da própria locadora que esqueceu a dele: as mesmas regras da
     * do cliente (SenhaProvisoria, sai só na resposta, nunca em log) e derruba as sessões dele.
     * O dono troca a própria senha em Minha conta.
     */
    @Transactional
    public SenhaProvisoriaResponse gerarSenhaProvisoria(Long locadoraId, Long funcionarioId) {
        Funcionario funcionario = funcionarios.findByIdAndLocadoraId(funcionarioId, locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Pessoa da equipe não encontrada"));
        if (funcionario.getPapel() != PapelFuncionario.ATENDENTE) {
            throw new RegraNegocioException("Use Minha conta para trocar a sua senha");
        }
        String senha = SenhaProvisoria.gerar();
        funcionario.trocarPorSenhaProvisoria(encoder.encode(senha), LocalDateTime.now(relogio));
        sessoes.senhaTrocada(funcionario);
        return new SenhaProvisoriaResponse(senha);
    }
}
