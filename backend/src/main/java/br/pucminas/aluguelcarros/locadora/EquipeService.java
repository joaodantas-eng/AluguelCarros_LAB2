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

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.regras.Senha;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.ValidadorDeSessao;

/** Equipe da locadora: o dono lista, cadastra atendentes e desativa ou reativa quem não é dono. */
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
            // Dois cadastros do mesmo e-mail ao mesmo tempo: o índice único do banco recusa o segundo
            throw new RegraNegocioException(EMAIL_REPETIDO);
        }
    }

    /**
     * Ativa ou desativa alguém da equipe da própria locadora. Desativar derruba na hora os tokens já
     * emitidos (a mesma regra da troca de senha: grava senhaAlteradaEm e avisa o ValidadorDeSessao).
     */
    @Transactional
    public MembroEquipeResponse mudarAtivo(Long locadoraId, Long funcionarioId, boolean ativo) {
        Funcionario funcionario = funcionarios.findByIdAndLocadoraId(funcionarioId, locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Pessoa da equipe não encontrada"));
        if (!ativo && funcionario.getPapel() == PapelFuncionario.DONO) {
            throw new RegraNegocioException("O dono não pode ser desativado");
        }
        if (funcionario.isAtivo() && !ativo) {
            funcionario.encerrarSessoes(LocalDateTime.now(relogio));
            sessoes.senhaTrocada(funcionario);
        }
        funcionario.setAtivo(ativo);
        return MembroEquipeResponse.de(funcionario);
    }
}
