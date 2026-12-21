package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.comum.Busca;
import br.pucminas.aluguelcarros.contrato.ContratoRepository;
import br.pucminas.aluguelcarros.contrato.ContratoService;
import br.pucminas.aluguelcarros.contrato.ResumoContrato;
import br.pucminas.aluguelcarros.contrato.SituacaoContrato;
import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.exception.AcessoNegadoException;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.model.SituacaoMulta;
import br.pucminas.aluguelcarros.model.SituacaoPagamento;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.regras.Extras;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
import br.pucminas.aluguelcarros.regras.RegrasDoAluguel;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.MultaRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;

/** Trabalho da equipe sobre os pedidos da própria locadora; pedido de outra locadora é "não encontrado". */
@Service
public class PedidoLocadoraService {

    private final PedidoRepository pedidos;
    private final AutomovelRepository automoveis;
    private final FuncionarioRepository funcionarios;
    private final ContratoRepository contratos;
    private final ContratoService contratoService;
    private final ManutencaoService manutencao;
    private final MultaRepository multas;
    private final Clock relogio;

    public PedidoLocadoraService(PedidoRepository pedidos, AutomovelRepository automoveis,
            FuncionarioRepository funcionarios,
            ContratoRepository contratos, ContratoService contratoService, ManutencaoService manutencao,
            MultaRepository multas, Clock relogio) {
        this.pedidos = pedidos;
        this.automoveis = automoveis;
        this.funcionarios = funcionarios;
        this.contratos = contratos;
        this.contratoService = contratoService;
        this.manutencao = manutencao;
        this.multas = multas;
        this.relogio = relogio;
    }

    /** Os números do painel do dia e os avisos da frota, em consultas agregadas (sem carregar a lista). */
    @Transactional(readOnly = true)
    public ResumoDoDia resumoDoDia(UsuarioLogado logado) {
        LocalDateTime inicio = LocalDate.now(relogio).atStartOfDay();
        LocalDateTime fim = inicio.plusDays(1);
        Long locadoraId = logado.locadoraId();
        return new ResumoDoDia(
                pedidos.countByLocadoraIdAndStatusAndRetiradaGreaterThanEqualAndRetiradaLessThan(
                        locadoraId, StatusPedido.APROVADO, inicio, fim),
                pedidos.countByLocadoraIdAndStatusAndDevolucaoGreaterThanEqualAndDevolucaoLessThan(
                        locadoraId, StatusPedido.RETIRADO, inicio, fim),
                pedidos.countByLocadoraIdAndStatus(locadoraId, StatusPedido.EM_ANALISE),
                manutencao.contarVencendo(locadoraId),
                multas.countByAutomovelLocadoraIdAndSituacao(locadoraId, SituacaoMulta.PENDENTE));
    }

    // dia = "retirada" (aprovados com retirada hoje) ou "devolucao" (retirados com devolução hoje); vale no lugar do status
    @Transactional(readOnly = true)
    public Page<PedidoResponse> listar(UsuarioLogado logado, String status, String dia, Long numero, String busca,
            int page, int size) {
        PageRequest pagina = AutomovelLocadoraService.pagina(page, size, Sort.by("retirada", "id"));
        Page<PedidoAluguel> resultado;
        if (numero != null) {
            resultado = pedidos.findByLocadoraIdAndId(logado.locadoraId(), numero, pagina);
        } else if (busca != null && !busca.isBlank()) {
            resultado = pedidos.findAll(filtroComBusca(logado.locadoraId(), status, dia, busca.trim()), pagina);
        } else if (dia != null && !dia.isBlank()) {
            LocalDateTime inicio = LocalDate.now(relogio).atStartOfDay();
            LocalDateTime fim = inicio.plusDays(1);
            resultado = switch (dia.trim()) {
                case "retirada" -> pedidos.findByLocadoraIdAndStatusAndRetiradaGreaterThanEqualAndRetiradaLessThan(
                        logado.locadoraId(), StatusPedido.APROVADO, inicio, fim, pagina);
                case "devolucao" -> pedidos.findByLocadoraIdAndStatusAndDevolucaoGreaterThanEqualAndDevolucaoLessThan(
                        logado.locadoraId(), StatusPedido.RETIRADO, inicio, fim, pagina);
                default -> throw new RegraNegocioException("Dia inválido: " + dia);
            };
        } else {
            Set<StatusPedido> filtro = lerStatus(status);
            resultado = filtro.isEmpty()
                    ? pedidos.findByLocadoraId(logado.locadoraId(), pagina)
                    : pedidos.findByLocadoraIdAndStatusIn(logado.locadoraId(), filtro, pagina);
        }
        // Os contratos da página vêm numa consulta só, sem os PDFs
        Map<Long, ResumoContrato> porPedido = contratos.resumosPorPedido(
                resultado.getContent().stream().map(PedidoAluguel::getId).toList());
        return resultado.map(p -> PedidoResponse.paraEquipe(p, porPedido.get(p.getId())));
    }

    // Busca por cliente combinada com o dia ou o status; o filtro todo roda no banco
    private Specification<PedidoAluguel> filtroComBusca(Long locadoraId, String status, String dia, String busca) {
        Set<StatusPedido> statusDaLista = lerStatus(status);
        LocalDateTime inicioDoDia = LocalDate.now(relogio).atStartOfDay();
        boolean porDia = dia != null && !dia.isBlank();
        String tipoDeDia = porDia ? dia.trim() : null;
        if (porDia && !"retirada".equals(tipoDeDia) && !"devolucao".equals(tipoDeDia)) {
            throw new RegraNegocioException("Dia inválido: " + dia);
        }
        return (p, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            condicoes.add(cb.equal(p.get("locadora").get("id"), locadoraId));
            if ("retirada".equals(tipoDeDia)) {
                condicoes.add(cb.equal(p.get("status"), StatusPedido.APROVADO));
                condicoes.add(cb.greaterThanOrEqualTo(p.<LocalDateTime>get("retirada"), inicioDoDia));
                condicoes.add(cb.lessThan(p.<LocalDateTime>get("retirada"), inicioDoDia.plusDays(1)));
            } else if ("devolucao".equals(tipoDeDia)) {
                condicoes.add(cb.equal(p.get("status"), StatusPedido.RETIRADO));
                condicoes.add(cb.greaterThanOrEqualTo(p.<LocalDateTime>get("devolucao"), inicioDoDia));
                condicoes.add(cb.lessThan(p.<LocalDateTime>get("devolucao"), inicioDoDia.plusDays(1)));
            } else if (!statusDaLista.isEmpty()) {
                condicoes.add(p.get("status").in(statusDaLista));
            }
            Join<PedidoAluguel, Cliente> cliente = p.join("cliente");
            List<Predicate> alternativas = new ArrayList<>();
            alternativas.add(Busca.nomeContem(cb, cliente.get("nome"), busca));
            if (Busca.pareceNumero(busca)) {
                alternativas.add(Busca.comecaCom(cb, cliente.get("cpf"), Busca.soDigitos(busca)));
            }
            condicoes.add(cb.or(alternativas.toArray(new Predicate[0])));
            return cb.and(condicoes.toArray(new Predicate[0]));
        };
    }

    @Transactional
    public PedidoResponse avaliar(UsuarioLogado logado, Long id, AvaliacaoRequest dados) {
        PedidoAluguel pedido = doPedido(logado, id);
        if (pedido.getStatus() != StatusPedido.EM_ANALISE) {
            throw new RegraNegocioException("Só é possível avaliar pedidos em análise");
        }
        if (dados.aprovado() && pedido.getRetirada().toLocalDate().isBefore(LocalDate.now(relogio))) {
            throw new RegraNegocioException("A data de retirada deste pedido já passou.");
        }
        // Cliente bloqueado depois de pedir: o pedido não pode ser aprovado (recusar continua valendo)
        if (dados.aprovado() && pedido.getCliente().getSituacao() == SituacaoCliente.BLOQUEADO) {
            throw new RegraNegocioException(
                    "Este cliente está bloqueado. Desbloqueie o cadastro antes de aprovar o pedido");
        }
        if (dados.aprovado()) {
            exigirDocumentosConferidos(pedido, dados.documentosConferidos());
        }
        boolean aprovarCliente = dados.aprovado() && Boolean.TRUE.equals(dados.aprovarCliente());
        String parecer = dados.parecer() == null ? "" : dados.parecer().trim();
        if (!dados.aprovado() && parecer.isEmpty()) {
            throw new RegraNegocioException("Informe o motivo da reprovação");
        }
        Funcionario avaliador = funcionarios.findByIdAndLocadoraId(logado.usuarioId(), logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Funcionário não encontrado"));
        pedido.setStatus(dados.aprovado() ? StatusPedido.APROVADO : StatusPedido.REPROVADO);
        pedido.setAvaliadoPor(avaliador);
        pedido.setParecer(parecer.isEmpty() ? null : parecer);
        // Só o cliente AGUARDANDO muda; quem já é APROVADO continua e o BLOQUEADO não passa da checagem acima
        if (aprovarCliente && pedido.getCliente().getSituacao() == SituacaoCliente.AGUARDANDO) {
            pedido.getCliente().setSituacao(SituacaoCliente.APROVADO);
        }
        return resposta(pedido);
    }

    // Aprovar exige ter marcado todos os documentos que o carro pede (lista ausente = nenhum marcado)
    private static void exigirDocumentosConferidos(PedidoAluguel pedido, Set<DocumentoExigido> conferidos) {
        Set<DocumentoExigido> marcados = conferidos == null ? Set.of() : conferidos;
        String faltam = pedido.getAutomovel().getDocumentosExigidos().stream()
                .filter(d -> !marcados.contains(d))
                .sorted()
                .map(PedidoLocadoraService::nomeDoDocumento)
                .collect(Collectors.joining(", "));
        if (!faltam.isEmpty()) {
            throw new RegraNegocioException("Marque os documentos recebidos para aprovar: " + faltam + ".");
        }
    }

    private static String nomeDoDocumento(DocumentoExigido documento) {
        return switch (documento) {
            case CNH -> "CNH";
            case COMPROVANTE_RESIDENCIA -> "comprovante de residência";
            case COMPROVANTE_RENDA -> "comprovante de renda";
            case CAUCAO -> "caução";
            case OUTRO -> "outro documento";
        };
    }

    @Transactional
    public PedidoResponse registrarRetirada(UsuarioLogado logado, Long id, RetiradaRequest dados) {
        PedidoAluguel pedido = doPedido(logado, id);
        if (pedido.getStatus() != StatusPedido.APROVADO) {
            throw new RegraNegocioException("Só é possível registrar a retirada de pedidos aprovados");
        }
        LocalDate diaAgendado = pedido.getRetirada().toLocalDate();
        if (LocalDate.now(relogio).isBefore(diaAgendado)) {
            throw new RegraNegocioException("A retirada só pode ser marcada a partir do dia agendado ("
                    + diaAgendado.format(DateTimeFormatter.ofPattern("dd/MM")) + ").");
        }
        // Mesma trava da reserva: duas retiradas do mesmo carro ao mesmo tempo esperam uma pela outra
        automoveis.travarPorId(pedido.getAutomovel().getId());
        pedidos.findByAutomovelIdAndStatusIn(pedido.getAutomovel().getId(), EnumSet.of(StatusPedido.RETIRADO))
                .stream().findFirst().ifPresent(retirado -> {
                    throw new RegraNegocioException("O carro ainda não foi devolvido do pedido nº " + retirado.getId()
                            + ". Registre a devolução dele antes.");
                });
        ResumoContrato contrato = contratos.resumoDoPedido(pedido.getId()).orElse(null);
        SituacaoContrato situacao = PedidoResponse.situacaoContrato(pedido, contrato);
        if (pedido.getLocadora().isExigirContrato() && situacao != SituacaoContrato.COMPLETO
                && situacao != SituacaoContrato.ASSINADO_BALCAO) {
            throw new RegraNegocioException("O contrato deste pedido ainda não foi assinado pelas duas partes");
        }
        pedido.setKmRetirada(dados.km());
        pedido.setCombustivelRetirada(dados.combustivel());
        pedido.setStatus(StatusPedido.RETIRADO);
        contratoService.aoRetirar(pedido);
        return resposta(pedido);
    }

    /**
     * Registra a devolução de um pedido RETIRADO. Num pedido já DEVOLVIDO, só o dono pode corrigir os dados pela
     * mesma rota: os extras são recalculados com as regras gravadas e, se o valor mudar, o pagamento dos extras
     * volta a "a combinar".
     */
    @Transactional
    public PedidoResponse registrarDevolucao(UsuarioLogado logado, Long id, DevolucaoRequest dados) {
        PedidoAluguel pedido = doPedido(logado, id);
        Extras extras = calcularDevolucao(logado, pedido, dados);
        if (extras.valorExtras().compareTo(pedido.getValorExtras()) != 0) {
            pedido.setExtrasPagos(false);
        }
        pedido.setKmDevolucao(dados.km());
        pedido.setCombustivelDevolucao(dados.combustivel());
        pedido.aplicarExtras(extras);
        pedido.setDevolucaoReal(dados.devolucaoReal());
        // Só a primeira passagem de RETIRADO para DEVOLVIDO grava a hora do registro; a correção do dono não mexe,
        // para não reabrir o prazo de apagar as fotos da devolução na vistoria
        if (pedido.getStatus() == StatusPedido.RETIRADO && pedido.getDevolucaoRegistradaEm() == null) {
            pedido.setDevolucaoRegistradaEm(LocalDateTime.now(relogio));
        }
        pedido.setStatus(StatusPedido.DEVOLVIDO);
        contratoService.aoDevolver(pedido);
        return resposta(pedido);
    }

    /** O mesmo cálculo e as mesmas validações da devolução, sem gravar nada. */
    @Transactional(readOnly = true)
    public PreviaDevolucaoResponse previaDaDevolucao(UsuarioLogado logado, Long id, DevolucaoRequest dados) {
        PedidoAluguel pedido = doPedido(logado, id);
        return PreviaDevolucaoResponse.de(pedido, dados.km(), calcularDevolucao(logado, pedido, dados));
    }

    // Valida a devolução (ou a correção, só do dono) e calcula os extras, sem mexer no pedido
    private Extras calcularDevolucao(UsuarioLogado logado, PedidoAluguel pedido, DevolucaoRequest dados) {
        if (pedido.getStatus() == StatusPedido.DEVOLVIDO) {
            if (!UsuarioLogado.DONO.equals(logado.perfil())) {
                throw new AcessoNegadoException("Só o dono pode corrigir uma devolução já registrada");
            }
        } else if (pedido.getStatus() != StatusPedido.RETIRADO) {
            throw new RegraNegocioException("Só é possível registrar a devolução de pedidos retirados");
        }
        LocalDateTime real = dados.devolucaoReal();
        if (real.isBefore(pedido.getRetirada())) {
            throw new RegraNegocioException("A devolução não pode ser antes da retirada");
        }
        if (real.isAfter(LocalDateTime.now(relogio))) {
            throw new RegraNegocioException("A devolução não pode ser no futuro");
        }
        if (dados.km() != null && pedido.getKmRetirada() != null && dados.km() < pedido.getKmRetirada()) {
            throw new RegraNegocioException("O km da devolução não pode ser menor que o da retirada");
        }
        // Extras sempre com as regras gravadas no pedido, nunca as atuais da locadora
        Extras extras = Extras.calcular(RegrasDoAluguel.doPedido(pedido), pedido.getQuantidadeDiarias(),
                pedido.getKmRetirada(), dados.km(), pedido.getDevolucao(), real);
        RegrasAluguel.conferirLimiteDeValor(extras.valorKmExtra(), extras.valorAtraso(), extras.valorExtras());
        return extras;
    }

    // Marca ou desmarca o pagamento dos extras da devolução, separado do pagamento do aluguel
    @Transactional
    public PedidoResponse registrarPagamentoDosExtras(UsuarioLogado logado, Long id, boolean pago) {
        PedidoAluguel pedido = doPedido(logado, id);
        if (pedido.getValorExtras().signum() <= 0) {
            throw new RegraNegocioException("Este pedido não tem extras para pagar");
        }
        pedido.setExtrasPagos(pago);
        return resposta(pedido);
    }

    // Marca ou desmarca o pagamento. Marcar de novo não muda o momento em que foi pago.
    @Transactional
    public PedidoResponse registrarPagamento(UsuarioLogado logado, Long id, boolean pago) {
        PedidoAluguel pedido = doPedido(logado, id);
        // Desfazer vale em qualquer status (um pedido pago e depois cancelado precisa poder voltar a "a combinar")
        if (pago && !EnumSet.of(StatusPedido.APROVADO, StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO).contains(pedido.getStatus())) {
            throw new RegraNegocioException("Só dá para marcar como pago um pedido aprovado, retirado ou devolvido");
        }
        if (pago && pedido.getSituacaoPagamento() != SituacaoPagamento.PAGO) {
            pedido.setSituacaoPagamento(SituacaoPagamento.PAGO);
            pedido.setPagoEm(LocalDateTime.now(relogio).truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
        } else if (!pago) {
            pedido.setSituacaoPagamento(SituacaoPagamento.A_COMBINAR);
            pedido.setPagoEm(null);
        }
        return resposta(pedido);
    }

    @Transactional
    public PedidoResponse cancelar(UsuarioLogado logado, Long id) {
        PedidoAluguel pedido = doPedido(logado, id);
        if (pedido.getStatus() != StatusPedido.APROVADO) {
            throw new RegraNegocioException("Só é possível cancelar pedidos aprovados");
        }
        pedido.setStatus(StatusPedido.CANCELADO);
        contratoService.aoCancelar(pedido);
        return resposta(pedido);
    }

    private PedidoResponse resposta(PedidoAluguel pedido) {
        return PedidoResponse.paraEquipe(pedido, contratos.resumoDoPedido(pedido.getId()).orElse(null));
    }

    private PedidoAluguel doPedido(UsuarioLogado logado, Long id) {
        return pedidos.findByIdAndLocadoraId(id, logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
    }

    // Lista separada por vírgula; vazio = sem filtro
    private static Set<StatusPedido> lerStatus(String texto) {
        Set<StatusPedido> status = EnumSet.noneOf(StatusPedido.class);
        if (texto == null) {
            return status;
        }
        for (String nome : Arrays.stream(texto.split(",")).map(String::trim).filter(n -> !n.isEmpty()).toList()) {
            try {
                status.add(StatusPedido.valueOf(nome));
            } catch (IllegalArgumentException e) {
                throw new RegraNegocioException("Status inválido: " + nome);
            }
        }
        return status;
    }
}
