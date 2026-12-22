package br.pucminas.aluguelcarros.plataforma;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.comum.Restricoes;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.locadora.SenhaProvisoriaResponse;
import br.pucminas.aluguelcarros.model.CorLocadora;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.regras.Cnpj;
import br.pucminas.aluguelcarros.regras.Email;
import br.pucminas.aluguelcarros.regras.SenhaProvisoria;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.FiltroLocadoraAtiva;
import br.pucminas.aluguelcarros.seguranca.ValidadorDeSessao;

/** O que o administrador da plataforma faz: cadastrar locadoras com o dono, desativar e recuperar a senha do dono. */
@Service
public class PlataformaService {

    private static final String CNPJ_REPETIDO = "Já existe uma locadora com este CNPJ";
    private static final String SLUG_REPETIDO = "Este endereço no site já é de outra locadora. Escolha outro.";
    private static final String EMAIL_REPETIDO = "Este e-mail já é usado por alguém da equipe de uma locadora";

    // Vai na URL da vitrine (/l/{slug}): letras minúsculas sem acento, números e hífen no meio
    private static final Pattern FORMATO_SLUG = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private final LocadoraRepository locadoras;
    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder encoder;
    private final ValidadorDeSessao sessoes;
    private final FiltroLocadoraAtiva filtroLocadoraAtiva;
    private final Clock relogio;

    public PlataformaService(LocadoraRepository locadoras, FuncionarioRepository funcionarios, PasswordEncoder encoder,
            ValidadorDeSessao sessoes, FiltroLocadoraAtiva filtroLocadoraAtiva, Clock relogio) {
        this.locadoras = locadoras;
        this.funcionarios = funcionarios;
        this.encoder = encoder;
        this.sessoes = sessoes;
        this.filtroLocadoraAtiva = filtroLocadoraAtiva;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<LocadoraDaPlataformaResponse> listar() {
        // Uma consulta só para os donos; se houver dois, vale o primeiro cadastrado
        Map<Long, Funcionario> donos = funcionarios.findByPapelOrderById(PapelFuncionario.DONO).stream()
                .collect(Collectors.toMap(f -> f.getLocadora().getId(), f -> f, (primeiro, outro) -> primeiro));
        return locadoras.findAll(Sort.by(Sort.Order.asc("nome").ignoreCase(), Sort.Order.asc("id"))).stream()
                .map(l -> LocadoraDaPlataformaResponse.de(l, donos.get(l.getId())))
                .toList();
    }

    /** Cria a locadora, já ativa, e o dono com uma senha provisória. Se algo falha, nada é gravado. */
    @Transactional
    public LocadoraCriadaResponse cadastrar(NovaLocadoraRequest dados) {
        String cnpj = Cnpj.exigirValido(dados.cnpj());
        String slug = dados.slug().trim();
        if (slug.length() < 3 || slug.length() > 60 || !FORMATO_SLUG.matcher(slug).matches()) {
            throw new RegraNegocioException(
                    "O endereço no site precisa ter de 3 a 60 caracteres: letras minúsculas sem acento, números e hífen");
        }
        String email = Email.exigirValido(dados.donoEmail());
        String telefone = telefone(dados.telefone(), "telefone");
        String whatsapp = telefone(dados.whatsapp(), "WhatsApp");
        if (locadoras.existsByCnpj(cnpj)) {
            throw new RegraNegocioException(CNPJ_REPETIDO);
        }
        if (locadoras.existsBySlug(slug)) {
            throw new RegraNegocioException(SLUG_REPETIDO);
        }
        if (funcionarios.buscarPorEmail(email).isPresent()) {
            throw new RegraNegocioException(EMAIL_REPETIDO);
        }

        Locadora locadora = new Locadora();
        locadora.setNome(dados.nome().trim());
        locadora.setSlug(slug);
        locadora.setCnpj(cnpj);
        locadora.setCorPrincipal(CorLocadora.padrao().brand());
        locadora.setEndereco(dados.endereco().trim());
        locadora.setTelefone(telefone);
        locadora.setWhatsapp(whatsapp);

        String senha = SenhaProvisoria.gerar();
        Funcionario dono = new Funcionario();
        dono.setNome(dados.donoNome().trim());
        dono.setEmail(email);
        dono.setPapel(PapelFuncionario.DONO);
        dono.setSenha(encoder.encode(senha));
        dono.setLocadora(locadora);
        try {
            locadoras.saveAndFlush(locadora);
            funcionarios.saveAndFlush(dono);
        } catch (DataIntegrityViolationException e) {
            // Dois cadastros iguais ao mesmo tempo: o índice único do banco recusa o segundo
            throw repetido(e);
        }
        return new LocadoraCriadaResponse(LocadoraDaPlataformaResponse.de(locadora, dono), senha);
    }

    /**
     * Desativar tira a vitrine do ar e derruba na hora quem está logado (equipe e clientes). Nada é apagado: reativar
     * traz tudo de volta.
     */
    @Transactional
    public LocadoraDaPlataformaResponse mudarAtivo(Long id, boolean ativa) {
        Locadora locadora = locadora(id);
        locadora.setAtiva(ativa);
        filtroLocadoraAtiva.situacaoMudou(id);
        return LocadoraDaPlataformaResponse.de(locadora, dono(id));
    }

    @Transactional
    public SenhaProvisoriaResponse gerarSenhaDoDono(Long id) {
        locadora(id);
        Funcionario dono = dono(id);
        if (dono == null) {
            throw new NaoEncontradoException("Esta locadora não tem dono cadastrado");
        }
        String senha = SenhaProvisoria.gerar();
        dono.trocarPorSenhaProvisoria(encoder.encode(senha), LocalDateTime.now(relogio));
        sessoes.senhaTrocada(dono);
        return new SenhaProvisoriaResponse(senha);
    }

    private Locadora locadora(Long id) {
        return locadoras.findById(id).orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
    }

    private Funcionario dono(Long locadoraId) {
        return funcionarios.findFirstByLocadoraIdAndPapelOrderById(locadoraId, PapelFuncionario.DONO).orElse(null);
    }

    private static RuntimeException repetido(DataIntegrityViolationException e) {
        if (Restricoes.violou(e, "uk_locadoras_cnpj")) {
            return new RegraNegocioException(CNPJ_REPETIDO);
        }
        if (Restricoes.violou(e, "uk_locadoras_slug")) {
            return new RegraNegocioException(SLUG_REPETIDO);
        }
        if (Restricoes.violou(e, "uk_funcionarios_email")) {
            return new RegraNegocioException(EMAIL_REPETIDO);
        }
        return e;
    }

    // DDD e número: 10 ou 11 dígitos, sem o 55 do país
    private static String telefone(String valor, String campo) {
        String digitos = valor.replaceAll("\\D", "");
        if ((digitos.length() == 12 || digitos.length() == 13) && digitos.startsWith("55")) {
            digitos = digitos.substring(2);
        }
        if (digitos.length() != 10 && digitos.length() != 11) {
            throw new RegraNegocioException("Confira o " + campo + ": digite o DDD e o número");
        }
        return digitos;
    }
}
