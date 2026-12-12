package br.pucminas.aluguelcarros.midia;

import java.awt.Dimension;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.LocadoraLogo;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.LocadoraLogoRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;

/** Fotos dos carros e logo da locadora. O tipo do arquivo vem sempre dos bytes, nunca do nome nem do tipo declarado. */
@Service
public class MidiaService {

    static final int MAXIMO_FOTOS_POR_CARRO = 8;
    public static final long TAMANHO_MAXIMO_FOTO = 5L * 1024 * 1024;
    static final long TAMANHO_MAXIMO_LOGO = 1024L * 1024;
    static final String TIPO_INVALIDO = "Envie uma foto em JPEG, PNG ou WebP";
    public static final String FOTO_GRANDE_DEMAIS = "A foto pode ter no máximo 5 MB";
    static final String LOGO_GRANDE_DEMAIS = "O logo pode ter no máximo 1 MB";
    /** Fotos do carro e da vistoria são gravadas com no máximo 1600 px no lado maior. */
    public static final int LADO_MAXIMO_FOTO = 1600;
    static final int LADO_MAXIMO_LOGO = 2000;
    static final String LOGO_LADO_DEMAIS = "O logo pode ter no máximo 2000 pixels de lado.";

    private final FotoAutomovelRepository fotos;
    private final AutomovelRepository automoveis;
    private final LocadoraRepository locadoras;
    private final LocadoraLogoRepository logos;
    private final Clock relogio;
    private final TransactionTemplate transacao;

    public MidiaService(FotoAutomovelRepository fotos, AutomovelRepository automoveis, LocadoraRepository locadoras,
            LocadoraLogoRepository logos, Clock relogio, PlatformTransactionManager transacoes) {
        this.fotos = fotos;
        this.automoveis = automoveis;
        this.locadoras = locadoras;
        this.logos = logos;
        this.relogio = relogio;
        this.transacao = new TransactionTemplate(transacoes);
    }

    // ---------- fotos: leitura ----------

    /** Fotos de um carro na ordem da galeria, sem ler os bytes. */
    @Transactional(readOnly = true)
    public List<FotoResponse> fotosDe(Long automovelId, String slug) {
        return fotosDe(List.of(automovelId), slug).get(automovelId);
    }

    /**
     * Fotos de vários carros numa consulta só (sem ler os bytes). Todo carro pedido aparece no mapa,
     * com lista vazia se não tiver fotos. Só entram fotos de carros da locadora do slug.
     */
    @Transactional(readOnly = true)
    public Map<Long, List<FotoResponse>> fotosDe(Collection<Long> automovelIds, String slug) {
        Map<Long, List<FotoResponse>> porCarro = new LinkedHashMap<>();
        automovelIds.forEach(id -> porCarro.put(id, new ArrayList<>()));
        if (automovelIds.isEmpty()) {
            return porCarro;
        }
        for (FotoAutomovelRepository.Resumo foto : fotos.resumosDosCarros(automovelIds, slug)) {
            porCarro.get(foto.getAutomovelId()).add(FotoResponse.de(foto.getId(), slug, foto.getOrdem()));
        }
        return porCarro;
    }

    /** Bytes da foto para a vitrine; foto inexistente, de outra locadora, de carro desativado ou de locadora inativa é 404. */
    @Transactional(readOnly = true)
    public ArquivoDeImagem foto(String slug, Long fotoId) {
        return fotos.findByIdAndAutomovelLocadoraSlugAndAutomovelAtivoTrueAndAutomovelLocadoraAtivaTrue(fotoId, slug)
                .map(f -> new ArquivoDeImagem(f.getTipo(), f.getBytes()))
                .orElseThrow(() -> new NaoEncontradoException("Foto não encontrada"));
    }

    // ---------- fotos: equipe ----------

    /**
     * Bytes da foto para as telas da equipe (com token). Vale para carro desativado, que a vitrine não mostra;
     * foto de outro carro ou de outra locadora é 404.
     */
    @Transactional(readOnly = true)
    public ArquivoDeImagem fotoDaEquipe(Long locadoraId, Long automovelId, Long fotoId) {
        return fotos.findByIdAndAutomovelIdAndAutomovelLocadoraId(fotoId, automovelId, locadoraId)
                .map(f -> new ArquivoDeImagem(f.getTipo(), f.getBytes()))
                .orElseThrow(() -> new NaoEncontradoException("Foto não encontrada"));
    }

    // A foto é conferida e reduzida antes da transação: o carro só fica travado (e a conexão presa) para gravar
    public FotoResponse adicionarFoto(Long locadoraId, Long automovelId, MultipartFile arquivo) {
        FotoPreparada foto = fotoPreparada(arquivo);
        return transacao.execute(status -> {
            Automovel carro = carroTravado(locadoraId, automovelId);
            long quantas = fotos.countByAutomovelId(automovelId);
            if (quantas >= MAXIMO_FOTOS_POR_CARRO) {
                throw new RegraNegocioException("Cada carro pode ter no máximo " + MAXIMO_FOTOS_POR_CARRO + " fotos");
            }
            FotoAutomovel nova = fotos.save(new FotoAutomovel(carro, (int) quantas, foto.tipo(), foto.bytes(),
                    LocalDateTime.now(relogio)));
            return FotoResponse.de(nova.getId(), carro.getLocadora().getSlug(), nova.getOrdem());
        });
    }

    @Transactional
    public List<FotoResponse> reordenar(Long locadoraId, Long automovelId, List<Long> ids) {
        Automovel carro = carroTravado(locadoraId, automovelId);
        List<FotoAutomovelRepository.Resumo> atuais = fotos.resumosDoCarro(automovelId);
        HashSet<Long> esperados = new HashSet<>();
        atuais.forEach(f -> esperados.add(f.getId()));
        if (ids.size() != atuais.size() || !esperados.equals(new HashSet<>(ids))) {
            throw new RegraNegocioException("Envie a ordem de todas as fotos do carro");
        }
        return numerar(ids, carro.getLocadora().getSlug());
    }

    @Transactional
    public void apagarFoto(Long locadoraId, Long automovelId, Long fotoId) {
        carroTravado(locadoraId, automovelId);
        if (fotos.apagarDoCarro(fotoId, automovelId) == 0) {
            throw new NaoEncontradoException("Foto não encontrada");
        }
        // As que sobraram voltam a ocupar 0..n-1, sem buracos
        numerar(fotos.resumosDoCarro(automovelId).stream().map(FotoAutomovelRepository.Resumo::getId).toList(), null);
    }

    // ---------- logo ----------

    @Transactional
    public void trocarLogo(Long locadoraId, MultipartFile arquivo) {
        Locadora locadora = locadora(locadoraId);
        byte[] bytes = bytesValidos(arquivo, TAMANHO_MAXIMO_LOGO, LOGO_GRANDE_DEMAIS);
        Dimension lados = dimensoesAceitas(bytes);
        if (Math.max(lados.width, lados.height) > LADO_MAXIMO_LOGO) {
            throw new RegraNegocioException(LOGO_LADO_DEMAIS);
        }
        locadora.setLogoTipo(TipoImagem.detectar(bytes).orElseThrow().getTipoMime());
        locadora.setLogoAtualizadoEm(LocalDateTime.now(relogio));
        locadoras.save(locadora);
        logos.save(new LocadoraLogo(locadoraId, bytes));
    }

    @Transactional
    public void apagarLogo(Long locadoraId) {
        Locadora locadora = locadora(locadoraId);
        locadora.setLogoTipo(null);
        locadora.setLogoAtualizadoEm(null);
        locadoras.save(locadora);
        logos.deleteById(locadoraId);
    }

    /** Bytes do logo para a vitrine; sem logo, ou locadora inexistente, é 404. */
    @Transactional(readOnly = true)
    public ArquivoDeImagem logo(String slug) {
        Locadora locadora = locadoras.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new NaoEncontradoException("Logo não encontrado"));
        if (locadora.getLogoTipo() == null) {
            throw new NaoEncontradoException("Logo não encontrado");
        }
        return logos.findById(locadora.getId())
                .map(l -> new ArquivoDeImagem(locadora.getLogoTipo(), l.getBytes()))
                .orElseThrow(() -> new NaoEncontradoException("Logo não encontrado"));
    }

    // ---------- apoio ----------

    // Dá a ordem 0..n-1 na sequência recebida; com slug nulo só renumera (sem montar resposta)
    private List<FotoResponse> numerar(List<Long> ids, String slug) {
        for (int ordem = 0; ordem < ids.size(); ordem++) {
            fotos.mudarOrdem(ids.get(ordem), ordem);
        }
        if (slug == null) {
            return List.of();
        }
        return IntStream.range(0, ids.size())
                .mapToObj(ordem -> FotoResponse.de(ids.get(ordem), slug, ordem)).toList();
    }

    /** Tamanho primeiro (barato), depois o tipo pelos bytes mágicos. */
    private static byte[] bytesValidos(MultipartFile arquivo, long maximo, String mensagemGrande) {
        if (arquivo.getSize() > maximo) {
            throw new RegraNegocioException(mensagemGrande);
        }
        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível ler o arquivo enviado");
        }
        if (TipoImagem.detectar(bytes).isEmpty()) {
            throw new RegraNegocioException(TIPO_INVALIDO);
        }
        return bytes;
    }

    /** Foto já conferida e, se grande, reduzida; o tipo é o dos bytes finais. */
    public record FotoPreparada(byte[] bytes, String tipo) {
    }

    /**
     * Confere tamanho, tipo e megapixels (pelo cabeçalho, sem decodificar) e reduz para 1600 px no lado maior,
     * em JPEG. Também usado pelas fotos da vistoria. Roda fora de transação: decodificar uma foto grande leva
     * tempo e memória.
     */
    public static FotoPreparada fotoPreparada(MultipartFile arquivo) {
        byte[] bytes = bytesValidos(arquivo, TAMANHO_MAXIMO_FOTO, FOTO_GRANDE_DEMAIS);
        dimensoesAceitas(bytes);
        byte[] pronta;
        try {
            pronta = Imagens.reduzir(bytes, LADO_MAXIMO_FOTO);
        } catch (IllegalArgumentException e) {
            // O cabeçalho foi lido, mas o ImageIO não decodifica os pixels (ex.: JPEG em CMYK): a foto já
            // passou pelos limites de bytes e de megapixels, então vai como veio, como antes da redução
            pronta = bytes;
        }
        return new FotoPreparada(pronta, TipoImagem.detectar(pronta).orElseThrow().getTipoMime());
    }

    // Dimensões pelo cabeçalho: sem cabeçalho legível não é imagem; acima de 40 megapixels é recusada
    private static Dimension dimensoesAceitas(byte[] bytes) {
        Dimension lados;
        try {
            lados = Imagens.dimensoes(bytes);
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(TIPO_INVALIDO);
        }
        if (Imagens.grandeDemais(lados)) {
            throw new RegraNegocioException(Imagens.GRANDE_DEMAIS);
        }
        return lados;
    }

    // Carro da locadora do token (outra locadora responde 404) com a linha travada,
    // para dois envios ao mesmo tempo não passarem do limite nem repetirem a ordem
    private Automovel carroTravado(Long locadoraId, Long automovelId) {
        automoveis.findByIdAndLocadoraId(automovelId, locadoraId)
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
        return automoveis.travarPorId(automovelId)
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
    }

    private Locadora locadora(Long locadoraId) {
        return locadoras.findById(locadoraId).orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
    }
}
