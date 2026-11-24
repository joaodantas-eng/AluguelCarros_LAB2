package br.pucminas.aluguelcarros.midia;

/** Bytes de uma foto ou logo prontos para sair na resposta, com o tipo detectado no envio. */
public record ArquivoDeImagem(String tipoMime, byte[] bytes) {
}
