package grupo4.backend.dto;

import grupo4.backend.models.enums.Especialidade;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ProfissionalRequest(
    @NotBlank(message = "Informe o tipo do profissional.")
    String tipo,

    @NotBlank(message = "Informe o nome do profissional.")
    String nome,

    @NotBlank(message = "Informe o registro profissional.")
    String registroProfissional,

    @NotBlank(message = "Informe o telefone.")
    String telefone,

    @NotBlank(message = "Informe o e-mail.")
    @Email(message = "E-mail inválido.")
    String email,

    Especialidade especialidade,

    String areaAtuacaoCirurgica
) {
}
