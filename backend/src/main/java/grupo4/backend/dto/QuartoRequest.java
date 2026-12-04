package grupo4.backend.dto;

import grupo4.backend.models.enums.TipoQuarto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record QuartoRequest(
    @Positive(message = "O número do quarto deve ser positivo.")
    int numero,

    @PositiveOrZero(message = "O andar não pode ser negativo.")
    int andar,

    @Positive(message = "A capacidade máxima deve ser positiva.")
    int capacidadeMaxima,

    @NotNull(message = "Informe o tipo do quarto.")
    TipoQuarto tipo
) {}
