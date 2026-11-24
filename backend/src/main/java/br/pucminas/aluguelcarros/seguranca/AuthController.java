package br.pucminas.aluguelcarros.seguranca;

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
import jakarta.validation.Valid;

/** Login do cliente (CPF, na vitrine da locadora) e da equipe (e-mail). Devolve o token JWT. */
@RestController
public class AuthController {

    private static final String ERRO_CLIENTE = "CPF ou senha inválidos";
    private static final String ERRO_EQUIPE = "E-mail ou senha inválidos";

    private final LocadoraRepository locadoras;
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    // Comparado quando o usuário não existe, para o tempo de resposta não revelar quem está cadastrado
    private final String senhaFicticia;

    public AuthController(LocadoraRepository locadoras, ClienteRepository clientes,
            FuncionarioRepository funcionarios, PasswordEncoder encoder, TokenService tokens) {
        this.locadoras = locadoras;
        this.clientes = clientes;
        this.funcionarios = funcionarios;
        this.encoder = encoder;
        this.tokens = tokens;
        this.senhaFicticia = encoder.encode("senha-ficticia-de-comparacao");
    }

    // Locadora inativa ou slug inexistente dá a mesma resposta de CPF/senha errados
    @PostMapping("/api/l/{slug}/login")
    public TokenResponse loginCliente(@PathVariable String slug, @Valid @RequestBody LoginClienteRequest dados) {
        String cpf = Cpf.normalizar(dados.cpf());
        Optional<Cliente> cliente = locadoras.findBySlugAndAtivaTrue(slug)
                .flatMap(locadora -> clientes.findByLocadoraIdAndCpf(locadora.getId(), cpf));
        return responder(conferirSenha(cliente, dados.senha(), ERRO_CLIENTE));
    }

    @PostMapping("/api/equipe/login")
    public TokenResponse loginEquipe(@Valid @RequestBody LoginEquipeRequest dados) {
        Optional<Funcionario> funcionario = funcionarios.findByEmail(dados.email().trim())
                .filter(f -> f.getLocadora().isAtiva());
        return responder(conferirSenha(funcionario, dados.senha(), ERRO_EQUIPE));
    }

    private <U extends Usuario> U conferirSenha(Optional<U> usuario, String senha, String erro) {
        boolean senhaConfere = encoder.matches(senha, usuario.map(Usuario::getSenha).orElse(senhaFicticia));
        if (usuario.isEmpty() || !senhaConfere) {
            throw new CredenciaisInvalidasException(erro);
        }
        return usuario.get();
    }

    private TokenResponse responder(Usuario usuario) {
        return new TokenResponse(tokens.gerar(usuario), usuario.getNome(), usuario.getPerfil(),
                usuario.getLocadora().getSlug());
    }
}
