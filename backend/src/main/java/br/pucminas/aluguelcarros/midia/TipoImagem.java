package br.pucminas.aluguelcarros.midia;

import java.util.Optional;

/** Tipos de imagem aceitos, reconhecidos pelos primeiros bytes do arquivo (nunca pelo nome nem pelo tipo declarado). */
public enum TipoImagem {
    JPEG("image/jpeg"),
    PNG("image/png"),
    WEBP("image/webp");

    private static final byte[] ASSINATURA_JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
    private static final byte[] ASSINATURA_PNG = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A };
    private static final byte[] RIFF = { 'R', 'I', 'F', 'F' };
    private static final byte[] WEBP_MARCA = { 'W', 'E', 'B', 'P' };
    private static final int POSICAO_WEBP = 8;

    private final String tipoMime;

    TipoImagem(String tipoMime) {
        this.tipoMime = tipoMime;
    }

    public String getTipoMime() {
        return tipoMime;
    }

    /** Vazio quando o início do arquivo não é de JPEG, PNG nem WebP. */
    public static Optional<TipoImagem> detectar(byte[] inicio) {
        if (comeca(inicio, 0, ASSINATURA_JPEG)) {
            return Optional.of(JPEG);
        }
        if (comeca(inicio, 0, ASSINATURA_PNG)) {
            return Optional.of(PNG);
        }
        // RIFF, 4 bytes de tamanho e depois WEBP
        if (comeca(inicio, 0, RIFF) && comeca(inicio, POSICAO_WEBP, WEBP_MARCA)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean comeca(byte[] bytes, int posicao, byte[] assinatura) {
        if (bytes == null || bytes.length < posicao + assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if (bytes[posicao + i] != assinatura[i]) {
                return false;
            }
        }
        return true;
    }
}
