package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.RegraCombustivel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Regras claras do aluguel nas configurações. Com km livre, limite e valor são ignorados (ficam nulos);
 * com limite, os dois são obrigatórios (conferido no service). Franquia e taxa nulas: sem a regra.
 */
public record RegrasRequest(
        @NotNull(message = "Escolha a regra de combustível") RegraCombustivel combustivel,
        @NotNull(message = "Diga se a quilometragem é livre") Boolean kmLivre,
        @Min(value = 50, message = "O limite de km por dia deve ficar entre 50 e 2000") @Max(value = 2000, message = "O limite de km por dia deve ficar entre 50 e 2000") Integer kmLimiteDia,
        @DecimalMin(value = "0", message = "O valor por km excedente não pode ser negativo") @Digits(integer = 8, fraction = 2, message = "O valor por km excedente pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais") BigDecimal valorKmExcedente,
        @DecimalMin(value = "0", message = "A franquia do seguro não pode ser negativa") @Digits(integer = 8, fraction = 2, message = "A franquia do seguro pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais") BigDecimal franquiaSeguro,
        @DecimalMin(value = "0", message = "A taxa por hora de atraso não pode ser negativa") @Digits(integer = 8, fraction = 2, message = "A taxa por hora de atraso pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais") BigDecimal taxaAtrasoHora) {
}
