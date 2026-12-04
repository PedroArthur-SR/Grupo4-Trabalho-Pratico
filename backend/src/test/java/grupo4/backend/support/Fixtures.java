package grupo4.backend.support;

import java.time.LocalDate;
import java.time.LocalTime;

import grupo4.backend.models.Cirurgiao;
import grupo4.backend.models.ConsultaRotina;
import grupo4.backend.models.MedicoClinicoGeral;
import grupo4.backend.models.MedicoEspecialista;
import grupo4.backend.models.Paciente;
import grupo4.backend.models.enums.Especialidade;

/** Objetos prontos para uso nos testes. */
public final class Fixtures {

    private Fixtures() {
    }

    public static Paciente paciente() {
        return new Paciente("Ana Souza", "(31) 99876-5432", "ana@email.com",
                "123.456.789-00", LocalDate.of(1990, 3, 12), null, null);
    }

    public static MedicoClinicoGeral clinico() {
        return new MedicoClinicoGeral("Dra. Marina Alves", "CRM-MG 51234",
                "(31) 99555-2020", "marina@hospital.com");
    }

    public static MedicoEspecialista especialista(Especialidade especialidade) {
        return new MedicoEspecialista("Dr. Carlos Lima", "CRM-MG 45678",
                "(31) 99555-1010", "carlos@hospital.com", especialidade);
    }

    public static Cirurgiao cirurgiao() {
        return new Cirurgiao("Dr. Rafael Costa", "CRM-MG 39876",
                "(31) 99555-3030", "rafael@hospital.com", "Ortopedia");
    }

    public static ConsultaRotina consultaRotina() {
        return new ConsultaRotina(LocalDate.now().plusDays(1),
                LocalTime.of(9, 0), "Check-up", paciente(), clinico());
    }
}
