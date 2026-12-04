package br.pucminas.aluguelcarros.cliente;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.contrato.ContratoService;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Perfil do cliente logado: ver, alterar e excluir a conta. */
@Service
public class PerfilClienteService {

    // Pedidos que impedem a exclusão da conta
    private static final Set<StatusPedido> EM_ANDAMENTO = EnumSet.of(
            StatusPedido.EM_ANALISE, StatusPedido.APROVADO, StatusPedido.RETIRADO);

    private static final int SENHA_MINIMA = 6;

    private final ClienteRepository clientes;
    private final PedidoRepository pedidos;
    private final ContratoService contratos;
    private final PasswordEncoder encoder;

    public PerfilClienteService(ClienteRepository clientes, PedidoRepository pedidos, ContratoService contratos,
            PasswordEncoder encoder) {
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.contratos = contratos;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public PerfilResponse ver(UsuarioLogado usuario) {
        return PerfilResponse.de(PedidoClienteService.clienteLogado(clientes, usuario));
    }

    @Transactional
    public PerfilResponse alterar(UsuarioLogado usuario, PerfilRequest dados) {
        Cliente cliente = PedidoClienteService.clienteLogado(clientes, usuario);
        String celular = dados.celular().replaceAll("\\D", "");
        if (celular.isEmpty()) {
            throw new RegraNegocioException("Informe o celular");
        }
        if (celular.length() < 10 || celular.length() > 11) {
            throw new RegraNegocioException("Celular deve ter DDD e número (10 ou 11 dígitos)");
        }
        // Senha nova vazia ou ausente = mantém a atual
        String senhaNova = dados.senhaNova();
        if (senhaNova != null && !senhaNova.isEmpty()) {
            if (senhaNova.length() < SENHA_MINIMA) {
                throw new RegraNegocioException("A senha precisa ter pelo menos 6 caracteres");
            }
            cliente.setSenha(encoder.encode(senhaNova));
        }
        cliente.setNome(dados.nome().trim());
        cliente.setCelular(celular);
        return PerfilResponse.de(cliente);
    }

    /**
     * Exclui a conta. Recusa se houver pedido em análise, aprovado ou retirado.
     * Os pedidos encerrados (cancelados, reprovados, devolvidos) são apagados junto, porque o sistema
     * não guarda dados de quem saiu. A exceção são os pedidos com contrato assinado: ficam sem o
     * cliente, guardados até o fim do prazo de 5 anos (veja ContratoService.aoExcluirConta).
     */
    @Transactional
    public void excluir(UsuarioLogado usuario) {
        Cliente cliente = PedidoClienteService.clienteLogado(clientes, usuario);
        if (pedidos.existsByClienteIdAndStatusIn(cliente.getId(), EM_ANDAMENTO)) {
            throw new RegraNegocioException("Você tem um aluguel em andamento");
        }
        contratos.aoExcluirConta(pedidos.findByClienteIdOrderByIdDesc(cliente.getId()));
        clientes.delete(cliente);
    }
}
