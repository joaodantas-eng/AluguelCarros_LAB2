package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cadastro ou edição de carro pela equipe. Os itens incluídos são limpos e conferidos no service;
 * arCondicionado e aprovacaoPropria ausentes contam como false.
 * O limite do ano (ano atual + 1) é conferido no service, com o Clock. */
public record AutomovelRequest(
        @NotBlank(message = "Informe a marca") @Size(max = 100, message = "A marca pode ter no máximo 100 caracteres") String marca,
        @NotBlank(message = "Informe o modelo") @Size(max = 100, message = "O modelo pode ter no máximo 100 caracteres") String modelo,
        @NotNull(message = "Informe o ano") Integer ano,
        @NotBlank(message = "Informe a cor") @Size(max = 50, message = "A cor pode ter no máximo 50 caracteres") String cor,
        @NotBlank(message = "Informe a placa") @Size(max = 10, message = "A placa pode ter no máximo 10 caracteres") String placa,
        @NotNull(message = "Informe o número da frota") @Min(value = 1, message = "O número da frota deve ser maior que zero") Integer numeroFrota,
        @NotNull(message = "Informe a categoria") Categoria categoria,
        @NotNull(message = "Informe o câmbio") Cambio cambio,
        @NotNull(message = "Informe a quantidade de lugares") @Min(value = 1, message = "Os lugares devem ficar entre 1 e 9") @Max(value = 9, message = "Os lugares devem ficar entre 1 e 9") Integer lugares,
        @NotNull(message = "Informe a quantidade de malas") @Min(value = 0, message = "As malas devem ficar entre 0 e 10") @Max(value = 10, message = "As malas devem ficar entre 0 e 10") Integer malas,
        @NotNull(message = "Informe o valor da diária") @DecimalMin(value = "0", inclusive = false, message = "O valor da diária deve ser maior que zero") @Digits(integer = 8, fraction = 2, message = "O valor da diária pode ter no máximo 2 casas decimais") BigDecimal valorDiaria,
        Set<DocumentoExigido> documentosExigidos,
        @Size(max = 300, message = "A observação pode ter no máximo 300 caracteres") String observacaoDocumentos,
        @Size(max = 10, message = "O código FIPE pode ter no máximo 10 caracteres") String codigoFipe,
        @Size(max = 30, message = "O combustível pode ter no máximo 30 caracteres") String combustivel,
        @DecimalMin(value = "0", message = "A caução não pode ser negativa") @Digits(integer = 8, fraction = 2, message = "A caução pode ter no máximo 2 casas decimais") BigDecimal caucao,
        List<String> itensIncluidos, Boolean arCondicionado, Boolean aprovacaoPropria) {
}
