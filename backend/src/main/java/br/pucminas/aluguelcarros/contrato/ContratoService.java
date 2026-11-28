package br.pucminas.aluguelcarros.contrato;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.LocadoraLogoRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Gera o contrato em PDF para o cliente assinar. Endereço, CNH e RG só entram no PDF. */
@Service
public class ContratoService {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TAMANHO_CODIGO = 8;
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH'h'mm");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ContratoRepository contratos;
    private final PedidoRepository pedidos;
    private final LocadoraLogoRepository logos;
    private final Clock relogio;
    private final SecureRandom sorteio = new SecureRandom();

    public ContratoService(ContratoRepository contratos, PedidoRepository pedidos,
            LocadoraLogoRepository logos, Clock relogio) {
        this.contratos = contratos;
        this.pedidos = pedidos;
        this.logos = logos;
        this.relogio = relogio;
    }

    @Transactional
    public byte[] gerar(UsuarioLogado cliente, Long pedidoId, DadosContratoRequest dados) {
        PedidoAluguel pedido = pedidos.findByIdAndClienteId(pedidoId, cliente.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        if (pedido.getStatus() != StatusPedido.APROVADO) {
            throw new RegraNegocioException("O contrato só pode ser gerado depois que o pedido for aprovado");
        }
        Locadora locadora = pedido.getLocadora();
        if (!locadora.isExigirContrato()) {
            throw new RegraNegocioException("Esta locadora não usa contrato pelo site");
        }
        // Validação depois de trim, com as mensagens exatas (sem prefixo de campo)
        String endereco = dados.endereco() == null ? "" : dados.endereco().trim();
        if (endereco.length() < 10 || endereco.length() > 200) {
            throw new RegraNegocioException("Informe o endereço completo");
        }
        String cnh = dados.cnh() == null ? "" : dados.cnh().replaceAll("\\D", "");
        if (cnh.length() != 11) {
            throw new RegraNegocioException("O número da CNH tem 11 dígitos");
        }
        String rg = dados.rg() == null ? "" : dados.rg().trim();
        if (rg.length() < 3 || rg.length() > 20) {
            throw new RegraNegocioException("Informe o RG");
        }

        ContratoLocacao contrato = contratos.findByPedidoId(pedidoId).orElse(null);
        if (contrato != null && (contrato.getSituacao() == SituacaoContrato.COMPLETO
                || contrato.getSituacao() == SituacaoContrato.ASSINADO_BALCAO
                || contrato.getHashFinal() != null)) {
            throw new RegraNegocioException("O contrato deste pedido já está completo");
        }
        if (contrato == null) {
            contrato = new ContratoLocacao(pedido, locadora.getId(), sortearCodigo());
        }

        LocalDateTime agora = LocalDateTime.now(relogio);
        String texto = ModeloContrato.preencher(
                locadora.getModeloContrato() != null ? locadora.getModeloContrato() : ModeloContrato.padrao(),
                valores(pedido, contrato.getCodigo(), agora.toLocalDate(), endereco, cnh, rg));
        byte[] logo = null;
        if (locadora.getLogoTipo() != null) {
            logo = logos.findById(locadora.getId()).map(l -> l.getBytes()).orElse(null);
        }
        byte[] pdf = GeradorContratoPdf.gerar(texto, contrato.getCodigo(), pedido.getId(), logo,
                locadora.getLogoTipo());

        contrato.setPdfGerado(pdf);
        contrato.setHashGerado(sha256(pdf));
        contrato.setGeradoEm(agora);
        contrato.setSituacao(SituacaoContrato.AGUARDANDO_CLIENTE);
        contrato.setPdfCliente(null);
        contrato.setHashCliente(null);
        contrato.setClienteEnviouEm(null);
        Cliente c = pedido.getCliente();
        contrato.setClienteNome(c.getNome());
        contrato.setClienteCpf(c.getCpf());
        contratos.save(contrato);
        return pdf;
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String sortearCodigo() {
        while (true) {
            StringBuilder sb = new StringBuilder(TAMANHO_CODIGO);
            for (int i = 0; i < TAMANHO_CODIGO; i++) {
                sb.append(ALFABETO.charAt(sorteio.nextInt(ALFABETO.length())));
            }
            if (!contratos.existsByCodigo(sb.toString())) {
                return sb.toString();
            }
        }
    }

    private static Map<String, String> valores(PedidoAluguel p, String codigo, LocalDate hoje,
            String endereco, String cnh, String rg) {
        Locadora l = p.getLocadora();
        Automovel a = p.getAutomovel();
        Cliente c = p.getCliente();
        Map<String, String> v = new HashMap<>();
        v.put("locadora.nome", l.getNome());
        v.put("locadora.cnpj", l.getCnpj());
        v.put("locadora.endereco", l.getEndereco());
        v.put("locadora.regras", l.getRegrasAluguel());
        v.put("carro.marca", a.getMarca());
        v.put("carro.modelo", a.getModelo());
        v.put("carro.ano", a.getAno() == null ? null : a.getAno().toString());
        v.put("carro.cor", a.getCor());
        v.put("carro.placa", a.getPlaca());
        v.put("carro.numeroFrota", a.getNumeroFrota() == null ? null : a.getNumeroFrota().toString());
        v.put("pedido.numero", p.getId().toString());
        v.put("pedido.retirada", p.getRetirada().format(DATA_HORA));
        v.put("pedido.devolucao", p.getDevolucao().format(DATA_HORA));
        v.put("pedido.diarias", p.getQuantidadeDiarias().toString());
        v.put("pedido.valorDiaria", dinheiro(p.getValorDiaria()));
        v.put("pedido.total", dinheiro(p.getValorTotal()));
        v.put("pedido.caucao", dinheiro(a.getCaucao()));
        v.put("pedido.itensIncluidos", a.getItensIncluidos() == null ? null : String.join(", ", a.getItensIncluidos()));
        v.put("cliente.nome", c.getNome());
        v.put("cliente.cpf", cpf(c.getCpf()));
        v.put("cliente.endereco", endereco);
        v.put("cliente.cnh", cnh);
        v.put("cliente.rg", rg);
        v.put("contrato.codigo", codigo);
        v.put("contrato.data", hoje.format(DATA));
        return v;
    }

    private static String dinheiro(BigDecimal valor) {
        if (valor == null) {
            return null;
        }
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        return "R$ " + f.format(valor);
    }

    private static String cpf(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return cpf;
        }
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }
}
