package grupo4.backend.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.enums.Prioridade;
import grupo4.backend.models.enums.StatusEmergencia;
import grupo4.backend.support.Fixtures;

class AtendimentoEmergenciaTest {

    private AtendimentoEmergencia novo() {
        return new AtendimentoEmergencia(LocalDate.now(), LocalTime.now(),
                Prioridade.CRITICA, Fixtures.paciente(), Fixtures.clinico());
    }

    @Test
    void comecaAguardandoAvaliacao() {
        assertEquals(StatusEmergencia.AGUARDANDO, novo().getStatusEmergencia());
    }

    @Test
    void fluxoCompleto() {
        AtendimentoEmergencia emergencia = novo();
        emergencia.iniciarAtendimento();
        assertEquals(StatusEmergencia.INICIADO, emergencia.getStatusEmergencia());

        emergencia.concluirAtendimento();
        assertEquals(StatusEmergencia.CONCLUIDO, emergencia.getStatusEmergencia());
    }

    @Test
    void naoPermiteConcluirSemIniciar() {
        assertThrows(RegraDeNegocioException.class,
                () -> novo().concluirAtendimento());
    }

    @Test
    void naoPermiteIniciarDuasVezes() {
        AtendimentoEmergencia emergencia = novo();
        emergencia.iniciarAtendimento();

        assertThrows(RegraDeNegocioException.class,
                emergencia::iniciarAtendimento);
    }

    @Test
    void exigePrioridade() {
        assertThrows(DadosInvalidosException.class,
                () -> new AtendimentoEmergencia(LocalDate.now(),
                        LocalTime.now(), null, Fixtures.paciente(),
                        Fixtures.clinico()));
    }

    @Test
    void prioridadesDefinidasPeloSistema() {
        assertEquals(4, Prioridade.values().length);
    }
}
