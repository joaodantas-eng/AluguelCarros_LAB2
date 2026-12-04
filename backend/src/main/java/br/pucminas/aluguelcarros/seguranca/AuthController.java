package br.pucminas.aluguelcarros.seguranca;

import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.dto.LoginClienteRequest;
import br.pucminas.aluguelcarros.dto.LoginEquipeRequest;
import br.pucminas.aluguelcarros.dto.TokenResponse;
import br.pucminas.aluguelcarros.exception.CredenciaisInvalidasException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Usuario;
import br.pucminas.aluguelcarros.regras.Cpf;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Login do cliente (CPF, na vitrine da locadora) e da equipe (e-mail). Devolve o token JWT.
 * Os dois passam pelo limite de tentativas (LimiteDeTentativas), por conta e por IP.
 *
 * O IP vem de getRemoteAddr. Com server.forward-headers-strategy=native, o Tomcat troca o IP da conexão
 * pelo do X-Forwarded-For só quando a conexão vem de um proxy interno (loopback ou rede privada); de
 * fora, o cabeçalho é ignorado e não dá para inventar um IP. Em produção o proxy na frente do
 * back-end precisa mandar o X-Forwarded-For; sem isso, todos os logins contam como o IP do proxy.
 */
@RestController
public class AuthController {

    private static final String ERRO_CLIENTE = "CPF ou senha inválidos";
    private static final String ERRO_EQUIPE = "E-mail ou senha inválidos";

    private final LocadoraRepository locadoras;
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final LimiteDeTentativas limite;

    // Comparado quando o usuário não existe, para o tempo de resposta não revelar quem está cadastrado
    private final String senhaFicticia;

    public AuthController(LocadoraRepository locadoras, ClienteRepository clientes,
            FuncionarioRepository funcionarios, PasswordEncoder encoder, TokenService tokens,
            LimiteDeTentativas limite) {
        this.locadoras = locadoras;
        this.clientes = clientes;
        this.funcionarios = funcionarios;
        this.encoder = encoder;
        this.tokens = tokens;
        this.limite = limite;
        this.senhaFicticia = encoder.encode("senha-ficticia-de-comparacao");
    }

    // Locadora inativa ou slug inexistente dá a mesma resposta de CPF/senha errados
    @PostMapping("/api/l/{slug}/login")
    public TokenResponse loginCliente(@PathVariable String slug, @Valid @RequestBody LoginClienteRequest dados,
            HttpServletRequest requisicao) {
        String cpf = Cpf.normalizar(dados.cpf());
        String conta = LimiteDeTentativas.contaDeCliente(slug, cpf);
        limite.reservar(conta, requisicao.getRemoteAddr());
        Optional<Cliente> cliente = locadoras.findBySlugAndAtivaTrue(slug)
                .flatMap(locadora -> clientes.findByLocadoraIdAndCpf(locadora.getId(), cpf));
        return responder(conferirSenha(cliente, dados.senha(), ERRO_CLIENTE, conta, requisicao.getRemoteAddr()));
    }

    @PostMapping("/api/equipe/login")
    public TokenResponse loginEquipe(@Valid @RequestBody LoginEquipeRequest dados, HttpServletRequest requisicao) {
        String email = dados.email().trim().toLowerCase(Locale.ROOT);
        String conta = LimiteDeTentativas.contaDaEquipe(email);
        limite.reservar(conta, requisicao.getRemoteAddr());
        // Desativado recebe a mesma resposta de e-mail ou senha errados
        Optional<Funcionario> funcionario = funcionarios.buscarPorEmail(email)
                .filter(f -> f.getLocadora().isAtiva() && f.isAtivo());
        return responder(conferirSenha(funcionario, dados.senha(), ERRO_EQUIPE, conta, requisicao.getRemoteAddr()));
    }

    private <U extends Usuario> U conferirSenha(Optional<U> usuario, String senha, String erro, String conta,
            String ip) {
        boolean senhaConfere = encoder.matches(senha, usuario.map(Usuario::getSenha).orElse(senhaFicticia));
        if (usuario.isEmpty() || !senhaConfere) {
            // A tentativa já foi contada como falha em limite.reservar
            throw new CredenciaisInvalidasException(erro);
        }
        limite.registrarSucesso(conta, ip);
        return usuario.get();
    }

    private TokenResponse responder(Usuario usuario) {
        return new TokenResponse(tokens.gerar(usuario), usuario.getNome(), usuario.getPerfil(),
                usuario.getLocadora().getSlug());
    }
}
