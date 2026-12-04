package grupo4.backend.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import grupo4.backend.models.enums.Especialidade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ConsultaRequest(
    @NotBlank(message = "Informe o tipo da consulta.")
    String tipo,

    @NotNull(message = "Informe a data da consulta.")
    LocalDate data,

    @NotNull(message = "Informe o horário da consulta.")
    LocalTime horario,

    @NotBlank(message = "Informe o motivo da consulta.")
    String motivo,

    @NotNull(message = "Informe o paciente.")
    Integer pacienteId,

    @NotNull(message = "Informe o profissional responsável.")
    Integer profissionalId,

    Especialidade especialidade
) {}
