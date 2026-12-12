package br.pucminas.aluguelcarros.app;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.midia.Imagens;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.LocadoraLogo;
import br.pucminas.aluguelcarros.repository.LocadoraLogoRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.vitrine.LocadoraPublicaResponse;

/**
 * Ícones PNG quadrados para instalar a vitrine e a área da equipe como app, desenhados com Java2D.
 * Com logo: o logo centralizado sobre fundo branco, com 12% de margem. Sem logo: a inicial do nome
 * em branco sobre a cor da marca. Ficam num cache em memória: uma entrada por slug e tamanho,
 * trocada quando o logo (logoAtualizadoEm), a cor ou o nome mudam.
 */
@Component
public class GeradorDeIcone {

    /** Os únicos tamanhos servidos; outro tamanho é 404. */
    public static final int PEQUENO = 192;
    public static final int GRANDE = 512;

    static final double MARGEM = 0.12;
    static final Color FUNDO_DA_EQUIPE = new Color(0x111111);
    static final String LETRAS_DA_EQUIPE = "AC";

    static {
        // Mesmo cuidado do GeradorContratoPdf: no jar do Spring Boot o leitor de WebP (TwelveMonkeys)
        // só é achado se os plugins forem registrados de novo com o classloader certo
        ImageIO.scanForPlugins();
    }

    private record Gerado(String versao, byte[] png) {
    }

    private final LocadoraRepository locadoras;
    private final LocadoraLogoRepository logos;
    /** O que o desenho precisa da locadora, lido de uma vez; o logo só é lido quando o ícone precisa ser refeito. */
    private record DadosDoIcone(Long locadoraId, String versao, Color cor, String inicial, boolean temLogo) {
    }

    private final Map<String, Gerado> cache = new ConcurrentHashMap<>();
    private final TransactionTemplate leitura;

    public GeradorDeIcone(LocadoraRepository locadoras, LocadoraLogoRepository logos,
            PlatformTransactionManager transacoes) {
        this.locadoras = locadoras;
        this.logos = logos;
        // Leituras curtas: a conexão com o banco não fica presa enquanto o PNG é desenhado
        this.leitura = new TransactionTemplate(transacoes);
        this.leitura.setReadOnly(true);
    }

    public static boolean tamanhoValido(int tamanho) {
        return tamanho == PEQUENO || tamanho == GRANDE;
    }

    /** Ícone da vitrine; locadora inexistente ou inativa, ou tamanho fora de 192/512, é 404. */
    public byte[] daLocadora(String slug, int tamanho) {
        exigirTamanho(tamanho);
        DadosDoIcone dados = leitura.execute(status -> dadosDoIcone(slug));
        return doCache("l:" + slug + ":" + tamanho, dados.versao(), () -> {
            BufferedImage logo = dados.temLogo()
                    ? leitura.execute(status -> logos.findById(dados.locadoraId()))
                            .map(LocadoraLogo::getBytes).map(GeradorDeIcone::ler).orElse(null)
                    : null;
            return logo != null ? comLogo(logo, tamanho) : comLetras(dados.inicial(), dados.cor(), tamanho);
        });
    }

    // Roda dentro da leitura curta (TransactionTemplate); nada de desenho aqui
    private DadosDoIcone dadosDoIcone(String slug) {
        Locadora locadora = locadoras.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
        Color cor = Color.decode(LocadoraPublicaResponse.corDe(locadora).brand());
        String inicial = inicial(locadora.getNome());
        boolean temLogo = locadora.getLogoTipo() != null && locadora.getLogoAtualizadoEm() != null;
        String versao = (temLogo ? locadora.getLogoAtualizadoEm().toString() : "sem-logo")
                + "|" + cor.getRGB() + "|" + inicial;
        return new DadosDoIcone(locadora.getId(), versao, cor, inicial, temLogo);
    }

    /** Ícone da área da equipe: "AC" em branco sobre #111111. */
    public byte[] daEquipe(int tamanho) {
        exigirTamanho(tamanho);
        return doCache("equipe:" + tamanho, "", () -> comLetras(LETRAS_DA_EQUIPE, FUNDO_DA_EQUIPE, tamanho));
    }

    private byte[] doCache(String chave, String versao, Supplier<BufferedImage> desenhar) {
        Gerado gerado = cache.get(chave);
        if (gerado == null || !gerado.versao().equals(versao)) {
            gerado = new Gerado(versao, png(desenhar.get()));
            cache.put(chave, gerado);
        }
        return gerado.png();
    }

    private static void exigirTamanho(int tamanho) {
        if (!tamanhoValido(tamanho)) {
            throw new NaoEncontradoException("Ícone não encontrado");
        }
    }

    // ---------- desenho ----------

    /** O logo inteiro, sem distorcer, dentro do quadrado com 12% de margem, sobre fundo branco. */
    static BufferedImage comLogo(BufferedImage logo, int tamanho) {
        BufferedImage icone = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = icone.createGraphics();
        try {
            suavizar(g);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, tamanho, tamanho);
            double area = tamanho * (1 - 2 * MARGEM);
            double escala = Math.min(area / logo.getWidth(), area / logo.getHeight());
            int largura = Math.max(1, (int) Math.round(logo.getWidth() * escala));
            int altura = Math.max(1, (int) Math.round(logo.getHeight() * escala));
            g.drawImage(logo, (tamanho - largura) / 2, (tamanho - altura) / 2, largura, altura, null);
        } finally {
            g.dispose();
        }
        return icone;
    }

    /** Letras em branco, em negrito, centralizadas sobre a cor de fundo. */
    static BufferedImage comLetras(String letras, Color fundo, int tamanho) {
        BufferedImage icone = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = icone.createGraphics();
        try {
            suavizar(g);
            g.setColor(fundo);
            g.fillRect(0, 0, tamanho, tamanho);
            float corpo = tamanho * (letras.length() > 1 ? 0.40f : 0.55f);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(corpo)));
            FontMetrics medidas = g.getFontMetrics();
            int x = (tamanho - medidas.stringWidth(letras)) / 2;
            int y = (tamanho - medidas.getHeight()) / 2 + medidas.getAscent();
            g.setColor(Color.WHITE);
            g.drawString(letras, x, y);
        } finally {
            g.dispose();
        }
        return icone;
    }

    /** Primeira letra ou número do nome, em maiúscula; sem nenhum, "A". */
    static String inicial(String nome) {
        String limpo = Objects.requireNonNullElse(nome, "").strip();
        return limpo.codePoints()
                .filter(Character::isLetterOrDigit)
                .boxed()
                .findFirst()
                .map(c -> new String(Character.toChars(c)).toUpperCase(Locale.ROOT))
                .orElse("A");
    }

    private static void suavizar(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /**
     * Um logo que o ImageIO não consegue ler vira nulo, e o ícone cai na inicial, que fica no cache como
     * "sem ícone" (não tenta de novo a cada pedido). Acima de 40 megapixels nem decodifica; e mesmo um
     * OutOfMemoryError ao decodificar (logo antigo, gravado antes do limite) cai na inicial.
     */
    static BufferedImage ler(byte[] bytes) {
        try {
            if (Imagens.grandeDemais(Imagens.dimensoes(bytes))) {
                return null;
            }
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException | RuntimeException | Error e) {
            return null;
        }
    }

    private static byte[] png(BufferedImage imagem) {
        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            ImageIO.write(imagem, "png", saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
