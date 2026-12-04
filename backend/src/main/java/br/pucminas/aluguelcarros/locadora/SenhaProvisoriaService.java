package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.regras.SenhaProvisoria;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.seguranca.ValidadorDeSessao;

/**
 * "Esqueci minha senha" sem e-mail: a equipe gera uma senha provisória para um cliente da locadora e
 * manda pelo WhatsApp. A troca derruba as sessões antigas do cliente (a mesma regra do perfil).
 * A senha só sai na resposta: não é guardada em texto nem escrita em log.
 */
@Service
public class SenhaProvisoriaService {

    private final ClienteRepository clientes;
    private final PasswordEncoder encoder;
    private final ValidadorDeSessao sessoes;
    private final Clock relogio;

    public SenhaProvisoriaService(ClienteRepository clientes, PasswordEncoder encoder, ValidadorDeSessao sessoes,
            Clock relogio) {
        this.clientes = clientes;
        this.encoder = encoder;
        this.sessoes = sessoes;
        this.relogio = relogio;
    }

    @Transactional
    public SenhaProvisoriaResponse gerar(Long locadoraId, Long clienteId) {
        Cliente cliente = clientes.findByIdAndLocadoraId(clienteId, locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
        String senha = SenhaProvisoria.gerar();
        cliente.trocarPorSenhaProvisoria(encoder.encode(senha), LocalDateTime.now(relogio));
        sessoes.senhaTrocada(cliente);
        return new SenhaProvisoriaResponse(senha);
    }
}
