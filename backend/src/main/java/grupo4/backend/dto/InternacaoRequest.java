package grupo4.backend.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record InternacaoRequest(
    @NotNull(message = "Informe a data de entrada.")
    LocalDate dataEntrada,

    @NotNull(message = "Informe a data prevista de alta.")
    LocalDate dataPrevistaAlta,

    String observacoes,

    @NotNull(message = "Informe o paciente.")
    Integer pacienteId,

    @NotNull(message = "Informe o profissional responsável.")
    Integer profissionalId,

    @NotNull(message = "Informe o quarto.")
    Integer quartoId
) {}
