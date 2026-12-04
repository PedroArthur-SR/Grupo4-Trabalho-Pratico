package grupo4.backend.models;

import grupo4.backend.exceptions.DadosInvalidosException;

import java.time.LocalDate;
import java.time.LocalTime;

import grupo4.backend.models.enums.StatusConsulta;
import jakarta.persistence.Entity;

@Entity
public class ConsultaRotina extends Consulta {

    protected ConsultaRotina() {}

    public ConsultaRotina(
            LocalDate data,
            LocalTime horario,
            String motivo,
            Paciente paciente,
            MedicoClinicoGeral profissionalResponsavel) {

        super(
            data,
            horario,
            motivo,
            null,
            StatusConsulta.AGENDADA,
            profissionalResponsavel
        );

        setPaciente(paciente);
        if (!validarCondicoes()) {
        throw new DadosInvalidosException(
            "Dados inválidos para consulta de rotina."
    );
}
    }

     @Override
    public boolean validarCondicoes() {
        return getData() != null
                && getHorario() != null
                && getMotivo() != null
                && !getMotivo().isBlank()
                && getPaciente() != null
                && getProfissionalResponsavel() instanceof MedicoClinicoGeral;
    }

    @Override
    public String getTipo() {
        return "ROTINA";
    }
}
