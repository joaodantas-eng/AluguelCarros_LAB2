package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.contrato.ModeloContrato;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.CorLocadora;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;

@Service
public class ConfiguracoesService {

    private final LocadoraRepository locadoras;

    public ConfiguracoesService(LocadoraRepository locadoras) {
        this.locadoras = locadoras;
    }

    @Transactional(readOnly = true)
    public ConfiguracoesResponse buscar(Long locadoraId) {
        return ConfiguracoesResponse.de(locadora(locadoraId));
    }

    @Transactional
    public ConfiguracoesResponse atualizar(Long locadoraId, ConfiguracoesRequest dados) {
        Locadora locadora = locadora(locadoraId);
        locadora.setNome(dados.nome().trim());
        locadora.setCorPrincipal(corDaLista(dados.cor()).brand());
        locadora.setModoAprovacao(dados.modoAprovacao());
        locadora.setRegrasAluguel(dados.regrasAluguel() == null || dados.regrasAluguel().isBlank() ? null : dados.regrasAluguel().trim());
        locadora.setEndereco(dados.endereco().trim());
        locadora.setTelefone(soDigitos(dados.telefone(), "telefone"));
        locadora.setWhatsapp(soDigitos(dados.whatsapp(), "WhatsApp"));
        locadora.setIntervaloEntreAlugueisDias(dados.intervaloEntreAlugueisDias());
        if (dados.exigirContrato() != null) {
            locadora.setExigirContrato(dados.exigirContrato());
        }
        if (dados.modeloContrato() != null) {
            if (ModeloContrato.igualAoPadrao(dados.modeloContrato())) {
                locadora.setModeloContrato(null);
            } else {
                ModeloContrato.validar(dados.modeloContrato());
                locadora.setModeloContrato(dados.modeloContrato());
            }
        }
        if (dados.regras() != null) {
            aplicarRegras(locadora, dados.regras());
        }
        if (dados.descontos() != null) {
            locadora.setDescontoSemanaPct(semZero(dados.descontos().descontoSemanaPct()));
            locadora.setDescontoMesPct(semZero(dados.descontos().descontoMesPct()));
        }
        if (dados.pagamento() != null) {
            String chave = dados.pagamento().chavePix();
            locadora.setChavePix(chave == null || chave.isBlank() ? null : chave.trim());
        }
        locadora.setConfiguracoesRevisadas(true);
        return ConfiguracoesResponse.de(locadoras.save(locadora));
    }

    // Grava as regras do aluguel; com km livre, limite e valor ficam nulos. Dinheiro com 2 casas (HALF_UP).
    private static void aplicarRegras(Locadora locadora, RegrasRequest regras) {
        boolean livre = regras.kmLivre();
        if (!livre && regras.kmLimiteDia() == null) {
            throw new RegraNegocioException("Informe o limite de km por dia");
        }
        if (!livre && regras.valorKmExcedente() == null) {
            throw new RegraNegocioException("Informe o valor por km excedente");
        }
        locadora.setRegraCombustivel(regras.combustivel());
        locadora.setKmLivre(livre);
        locadora.setKmLimiteDia(livre ? null : regras.kmLimiteDia());
        locadora.setValorKmExcedente(livre ? null : dinheiro(regras.valorKmExcedente()));
        locadora.setFranquiaSeguro(dinheiro(regras.franquiaSeguro()));
        locadora.setTaxaAtrasoHora(dinheiro(regras.taxaAtrasoHora()));
    }

    // Desconto de 0% é o mesmo que não ter desconto: fica gravado como nulo
    private static Integer semZero(Integer pct) {
        return pct == null || pct == 0 ? null : pct;
    }

    private static BigDecimal dinheiro(BigDecimal valor) {
        return valor == null ? null : valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** O contrato padrão do site, para o dono usar de ponto de partida. */
    public ContratoPadraoResponse contratoPadrao() {
        return new ContratoPadraoResponse(ModeloContrato.padrao());
    }

    /** As cores que o dono pode escolher, na ordem da enum. */
    public List<CorResponse> cores() {
        return Arrays.stream(CorLocadora.values()).map(CorResponse::de).toList();
    }

    private static CorLocadora corDaLista(String codigo) {
        try {
            return CorLocadora.valueOf(codigo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException("Escolha uma das cores da lista");
        }
    }

    private Locadora locadora(Long locadoraId) {
        return locadoras.findById(locadoraId).orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
    }

    private static String soDigitos(String valor, String campo) {
        String digitos = valor.replaceAll("\\D", "");
        if (digitos.isEmpty()) {
            throw new RegraNegocioException("Informe um " + campo + " válido");
        }
        return digitos;
    }
}
