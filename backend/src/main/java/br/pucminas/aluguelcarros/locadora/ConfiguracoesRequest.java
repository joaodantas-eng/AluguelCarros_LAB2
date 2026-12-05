package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.ModoAprovacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Configurações editáveis pelo dono. Slug, CNPJ e logo não entram: o logo tem envio próprio. */
public record ConfiguracoesRequest(
        @NotBlank(message = "Informe o nome da locadora") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        @NotBlank(message = "Escolha uma das cores da lista") String cor,
        @NotNull(message = "Informe como os aluguéis são aprovados") ModoAprovacao modoAprovacao,
        @Size(max = 5000, message = "As regras podem ter no máximo 5000 caracteres") String regrasAluguel,
        @NotBlank(message = "Informe o endereço") @Size(max = 500, message = "O endereço pode ter no máximo 500 caracteres") String endereco,
        @NotBlank(message = "Informe o telefone") @Size(max = 30, message = "O telefone pode ter no máximo 30 caracteres") String telefone,
        @NotBlank(message = "Informe o WhatsApp") @Size(max = 30, message = "O WhatsApp pode ter no máximo 30 caracteres") String whatsapp,
        @NotNull(message = "Informe o intervalo entre aluguéis") @Min(value = 0, message = "O intervalo deve ficar entre 0 e 30 dias") @Max(value = 30, message = "O intervalo deve ficar entre 0 e 30 dias") Integer intervaloEntreAlugueisDias,
        // Nulo quer dizer "não muda"
        Boolean exigirContrato,
        // Nulo quer dizer "não muda"; texto igual ao padrão volta a usar o padrão
        String modeloContrato,
        // Nulo quer dizer "não muda"; quando vem, as seis regras são gravadas como chegaram
        @Valid RegrasRequest regras,
        // Nulo quer dizer "não muda"; quando vem, os dois descontos são gravados como chegaram (nulo = sem desconto)
        @Valid DescontosRequest descontos,
        // Nulo quer dizer "não muda"; quando vem, a chave Pix é gravada como chegou (nula ou em branco = sem chave)
        @Valid PagamentoRequest pagamento) {
}
