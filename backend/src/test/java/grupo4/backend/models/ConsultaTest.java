package grupo4.backend.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.enums.Especialidade;
import grupo4.backend.models.enums.StatusConsulta;
import grupo4.backend.support.Fixtures;

class ConsultaTest {

    private ConsultaRotina emAtendimento() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.alterarStatus(StatusConsulta.CONFIRMADA);
        consulta.alterarStatus(StatusConsulta.EM_ATENDIMENTO);
        return consulta;
    }

    @Test
    void consultaNovaComecaAgendada() {
        assertEquals(StatusConsulta.AGENDADA,
                Fixtures.consultaRotina().getStatusConsulta());
    }

    @Test
    void fluxoCompletoDaConsulta() {
        ConsultaRotina consulta = Fixtures.consultaRotina();

        assertTrue(consulta.alterarStatus(StatusConsulta.CONFIRMADA));
        assertTrue(consulta.alterarStatus(StatusConsulta.EM_ATENDIMENTO));
        consulta.realizar("Paciente saudável.");

        assertEquals(StatusConsulta.CONCLUIDA, consulta.getStatusConsulta());
        assertEquals("Paciente saudável.", consulta.getObservacoesMedicas());
    }

    @Test
    void consultaConcluidaNaoVoltaAAgendada() {
        ConsultaRotina consulta = emAtendimento();
        consulta.realizar("Ok");

        assertFalse(consulta.alterarStatus(StatusConsulta.AGENDADA));
        assertEquals(StatusConsulta.CONCLUIDA, consulta.getStatusConsulta());
    }

    @Test
    void consultaCanceladaNaoPodeSerConcluida() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.cancelar();

        assertFalse(consulta.alterarStatus(StatusConsulta.CONCLUIDA));
        assertThrows(RegraDeNegocioException.class,
                () -> consulta.realizar("Tentando concluir"));
        assertEquals(StatusConsulta.CANCELADA, consulta.getStatusConsulta());
    }

    @Test
    void naoPermiteCancelarDuasVezes() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.cancelar();

        assertThrows(RegraDeNegocioException.class, consulta::cancelar);
    }

    @Test
    void naoPermiteRealizarSemEstarEmAtendimento() {
        ConsultaRotina consulta = Fixtures.consultaRotina();

        assertThrows(RegraDeNegocioException.class,
                () -> consulta.realizar("Observações"));
    }

    @Test
    void realizarExigeObservacoes() {
        ConsultaRotina consulta = emAtendimento();

        assertThrows(DadosInvalidosException.class, () -> consulta.realizar(" "));
        assertThrows(DadosInvalidosException.class, () -> consulta.realizar(null));
        assertEquals(StatusConsulta.EM_ATENDIMENTO, consulta.getStatusConsulta());
    }

    @Test
    void alterarParaStatusNuloNaoFazNada() {
        ConsultaRotina consulta = Fixtures.consultaRotina();

        assertFalse(consulta.alterarStatus(null));
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatusConsulta());
    }

    @Test
    void consultaDeRotinaExigeMotivo() {
        assertThrows(DadosInvalidosException.class, () -> new ConsultaRotina(
                LocalDate.now(), LocalTime.NOON, " ",
                Fixtures.paciente(), Fixtures.clinico()));
    }

    @Test
    void consultaDeRotinaExigeDataEPaciente() {
        assertThrows(DadosInvalidosException.class, () -> new ConsultaRotina(
                null, LocalTime.NOON, "Check-up",
                Fixtures.paciente(), Fixtures.clinico()));
        assertThrows(DadosInvalidosException.class, () -> new ConsultaRotina(
                LocalDate.now(), LocalTime.NOON, "Check-up",
                null, Fixtures.clinico()));
    }

    @Test
    void consultaEspecializadaComEspecialidadeCompativel() {
        ConsultaEspecializada consulta = new ConsultaEspecializada(
                LocalDate.now(), LocalTime.NOON, "Dor no peito",
                Fixtures.paciente(),
                Fixtures.especialista(Especialidade.CARDIOLOGIA),
                Especialidade.CARDIOLOGIA);

        assertEquals(Especialidade.CARDIOLOGIA, consulta.getEspecialidade());
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatusConsulta());
        assertEquals("ESPECIALIZADA", consulta.getTipo());
    }

    @Test
    void consultaEspecializadaRejeitaEspecialidadeIncompativel() {
        assertThrows(DadosInvalidosException.class,
                () -> new ConsultaEspecializada(
                        LocalDate.now(), LocalTime.NOON, "Dor no joelho",
                        Fixtures.paciente(),
                        Fixtures.especialista(Especialidade.CARDIOLOGIA),
                        Especialidade.ORTOPEDIA));
    }

    @Test
    void consultaEspecializadaExigeEspecialidade() {
        assertThrows(DadosInvalidosException.class,
                () -> new ConsultaEspecializada(
                        LocalDate.now(), LocalTime.NOON, "Dor",
                        Fixtures.paciente(),
                        Fixtures.especialista(Especialidade.NEUROLOGIA),
                        null));
    }
}
