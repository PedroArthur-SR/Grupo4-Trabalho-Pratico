package grupo4.backend.models;

import grupo4.backend.exceptions.DadosInvalidosException;

import jakarta.persistence.Entity;

@Entity
public class MedicoClinicoGeral extends ProfissionalSaude {

    protected MedicoClinicoGeral() {
    }

    public MedicoClinicoGeral(
            String nome,
            String registroProfissional,
            String telefone,
            String email) {

        super(nome, registroProfissional, telefone, email);
    }

    public void registrarConsulta(ConsultaRotina consulta) {
        if (consulta == null) {
            throw new DadosInvalidosException(
                "A consulta não pode ser nula."
            );
        }

        consulta.setProfissionalResponsavel(this);

        if (!consulta.validarCondicoes()) {
            consulta.setProfissionalResponsavel(null);
            throw new DadosInvalidosException("Consulta inválida.");
        }
    }

    public void encaminharPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new DadosInvalidosException(
                "O paciente não pode ser nulo."
            );
        }
    }

    @Override
    public String getTipo() {
        return "CLINICO_GERAL";
    }
}
