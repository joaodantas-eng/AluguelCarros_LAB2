package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.regras.Senha;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.TokenService;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import br.pucminas.aluguelcarros.seguranca.ValidadorDeSessao;

/** Minha conta da equipe (dono e atendente): ver os próprios dados e trocar a própria senha. */
@Service
public class ContaService {

    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final ValidadorDeSessao sessoes;
    private final Clock relogio;
    private final LimiteDeTentativas limite;

    public ContaService(FuncionarioRepository funcionarios, PasswordEncoder encoder, TokenService tokens,
            ValidadorDeSessao sessoes, Clock relogio, LimiteDeTentativas limite) {
        this.funcionarios = funcionarios;
        this.encoder = encoder;
        this.tokens = tokens;
        this.sessoes = sessoes;
        this.relogio = relogio;
        this.limite = limite;
    }

    @Transactional(readOnly = true)
    public ContaResponse ver(UsuarioLogado usuario) {
        return ContaResponse.de(logado(usuario));
    }

    /**
     * Troca a própria senha: exige a atual e vale a regra da senha do cliente (6 a 72 bytes).
     * A senha atual tem o mesmo limite de tentativas do login (5 erradas em 15 minutos dão 429);
     * a senha atual certa zera o contador.
     * A troca derruba os tokens antigos (inclusive o desta requisição, e com eles as outras sessões):
     * a resposta leva um token novo, gerado depois da hora da troca, para a pessoa continuar logada.
     */
    @Transactional
    public NovoTokenResponse trocarSenha(UsuarioLogado usuario, TrocaSenhaRequest dados, String ip) {
        Funcionario funcionario = logado(usuario);
        String conta = LimiteDeTentativas.contaDaTrocaDeSenha(usuario.usuarioId());
        // A tentativa é reservada antes de conferir a senha e já conta como falha
        limite.reservar(conta, ip);
        if (!encoder.matches(dados.senhaAtual(), funcionario.getSenha())) {
            throw new RegraNegocioException("Senha atual incorreta");
        }
        limite.registrarSucesso(conta, ip);
        Senha.conferirNova(dados.senhaNova());
        if (encoder.matches(dados.senhaNova(), funcionario.getSenha())) {
            throw new RegraNegocioException(Senha.IGUAL_A_ATUAL);
        }
        funcionario.trocarSenha(encoder.encode(dados.senhaNova()), LocalDateTime.now(relogio));
        sessoes.senhaTrocada(funcionario);
        return new NovoTokenResponse(tokens.gerar(funcionario));
    }

    private Funcionario logado(UsuarioLogado usuario) {
        return funcionarios.findByIdAndLocadoraId(usuario.usuarioId(), usuario.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Conta não encontrada"));
    }
}
