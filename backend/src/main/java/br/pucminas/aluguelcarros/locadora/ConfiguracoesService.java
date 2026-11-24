package br.pucminas.aluguelcarros.locadora;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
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
        locadora.setCorPrincipal(dados.corPrincipal());
        locadora.setLogoUrl(dados.logoUrl() == null || dados.logoUrl().isBlank() ? null : dados.logoUrl().trim());
        locadora.setEndereco(dados.endereco().trim());
        locadora.setTelefone(soDigitos(dados.telefone(), "telefone"));
        locadora.setWhatsapp(soDigitos(dados.whatsapp(), "WhatsApp"));
        locadora.setIntervaloEntreAlugueisDias(dados.intervaloEntreAlugueisDias());
        return ConfiguracoesResponse.de(locadoras.save(locadora));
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
